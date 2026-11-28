package dev.southside.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.southside.module.impl.client.Renders;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public class MSAA {
   public static final int DEFAULT_INT = GL30.glGetInteger(36183);
   private static final Map<Integer, MSAA> INSTANCES = new HashMap<>();
   private static final List<MSAA> ACTIVE_INSTANCES = new ArrayList<>();
   @SerializedName("samples")
   public final int samples;
   @SerializedName("width")
   public int width = -1;
   @SerializedName("height")
   public int height = -1;
   @SerializedName("frameBufferId")
   public int frameBufferId = -1;
   @SerializedName("colorRenderbuffer")
   public int colorRenderbuffer = -1;
   @SerializedName("depthRenderbuffer")
   public int depthRenderbuffer = -1;
   @SerializedName("active")
   public boolean active;

   public static boolean framebufferInUse() {
      return !ACTIVE_INSTANCES.isEmpty();
   }

   public void createBuffers(int n, int n2) {
      RenderSystem.assertOnRenderThread();
      int n3 = RenderSystem.getDevice().getMaxTextureSize();
      if (n > 0 && n <= n3 && n2 > 0 && n2 <= n3) {
         this.width = n;
         this.height = n2;
         this.frameBufferId = GlStateManager.glGenFramebuffers();
         GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
         this.colorRenderbuffer = GL30.glGenRenderbuffers();
         GL30.glBindRenderbuffer(36161, this.colorRenderbuffer);
         GL30.glRenderbufferStorageMultisample(36161, this.samples, 32856, n, n2);
         GL30.glBindRenderbuffer(36161, 0);
         this.depthRenderbuffer = GL30.glGenRenderbuffers();
         GL30.glBindRenderbuffer(36161, this.depthRenderbuffer);
         GL30.glRenderbufferStorageMultisample(36161, this.samples, 6402, n, n2);
         GL30.glBindRenderbuffer(36161, 0);
         GL30.glFramebufferRenderbuffer(36160, 36064, 36161, this.colorRenderbuffer);
         GL30.glFramebufferRenderbuffer(36160, 36096, 36161, this.depthRenderbuffer);
         int status = GL30.glCheckFramebufferStatus(36160);
         if (status != 36053) {
            throw new IllegalStateException("MSAA framebuffer incomplete: 0x" + Integer.toHexString(status));
         }
         this.clear();
         GlStateManager._glBindFramebuffer(36160, 0);
      } else {
         throw new IllegalArgumentException("Window " + n + "x" + n2 + " size out of bounds (max. size: " + n3 + ")");
      }
   }

   public void clear() {
      GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
      GL11.glClearColor(1.0F, 1.0F, 1.0F, 0.0F);
      GL11.glClear(16640);
   }

   public static void runTask(Runnable action) {
      RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
      if ((Boolean)Renders.INSTANCE.msaa.getValue()) {
         use(Math.min(16, DEFAULT_INT), mainTarget, action);
      } else {
         int prevDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
         int prevRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
         GlHelper.bindWrite(mainTarget, true);
         try {
            action.run();
         } finally {
            GlStateManager._glBindFramebuffer(36009, prevDraw);
            GlStateManager._glBindFramebuffer(36008, prevRead);
         }
      }
   }

   public void unbindWrite() {
      GlStateManager._glBindFramebuffer(36160, 0);
      if (this.active) {
         this.active = false;
         ACTIVE_INSTANCES.remove(this);
      }
   }

   public MSAA(int n) {
      if (n < 2 || n > DEFAULT_INT) {
         throw new IllegalArgumentException(String.format("The number of samples should be >= %s and <= %s, got %s.", 2, DEFAULT_INT, n));
      }

      if ((n & n - 1) != 0) {
         throw new IllegalArgumentException("The number of samples must be a power of two.");
      }

      this.samples = n;
   }

   public void bindWrite(boolean setViewport) {
      GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
      if (setViewport) {
         GlStateManager._viewport(0, 0, this.width, this.height);
      }
      if (!this.active) {
         ACTIVE_INSTANCES.add(this);
         this.active = true;
      }
   }

   public void resize(int n, int n2) {
      if (this.width != n || this.height != n2 || this.frameBufferId < 0) {
         this.destroyBuffers();
         this.createBuffers(n, n2);
      }
   }

   public void destroyBuffers() {
      RenderSystem.assertOnRenderThread();
      this.unbindWrite();
      if (this.frameBufferId > -1) {
         GlStateManager._glBindFramebuffer(36160, 0);
         GlStateManager._glDeleteFramebuffers(this.frameBufferId);
         this.frameBufferId = -1;
      }

      if (this.colorRenderbuffer > -1) {
         GL30.glDeleteRenderbuffers(this.colorRenderbuffer);
         this.colorRenderbuffer = -1;
      }

      if (this.depthRenderbuffer > -1) {
         GL30.glDeleteRenderbuffers(this.depthRenderbuffer);
         this.depthRenderbuffer = -1;
      }

      this.width = -1;
      this.height = -1;
   }

   public static MSAA getMsaa(int n) {
      return INSTANCES.computeIfAbsent(n, MSAA::new);
   }

   public static void use(int n, RenderTarget framebuffer, Runnable action) {
      RenderSystem.assertOnRenderThread();
      MSAA msaa = getMsaa(n);
      msaa.resize(framebuffer.width, framebuffer.height);
      int fbId = GlHelper.getFboId(framebuffer);
      GlStateManager._glBindFramebuffer(36008, fbId);
      GlStateManager._glBindFramebuffer(36009, msaa.frameBufferId);
      GlStateManager._glBlitFrameBuffer(0, 0, msaa.width, msaa.height, 0, 0, msaa.width, msaa.height, 16384, 9729);
      msaa.bindWrite(true);
      action.run();
      msaa.unbindWrite();
      GlStateManager._glBindFramebuffer(36008, msaa.frameBufferId);
      GlStateManager._glBindFramebuffer(36009, fbId);
      GlStateManager._glBlitFrameBuffer(0, 0, msaa.width, msaa.height, 0, 0, msaa.width, msaa.height, 16384, 9729);
      msaa.clear();
      GlHelper.bindWrite(framebuffer, false);
   }
}
