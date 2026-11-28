package dev.southside.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL30C;

public class StencilFramebuffer {
   public static final StencilFramebuffer INSTANCE = new StencilFramebuffer();
   public static final List<StencilFramebuffer> stencilFramebuffers = new ArrayList<>();
   @SerializedName("width")
   public int width = -1;
   @SerializedName("height")
   public int height = -1;
   @SerializedName("frameBufferId")
   public int frameBufferId = -1;
   @SerializedName("colorTextureId")
   public int colorTextureId = -1;
   @SerializedName("depthStencilRenderbuffer")
   public int depthStencilRenderbuffer = -1;
   @SerializedName("active")
   public boolean active;

   public void unbindWrite() {
      GlStateManager._glBindFramebuffer(36160, 0);
      if (this.active) {
         this.active = false;
         stencilFramebuffers.remove(this);
      }
   }

   public void bindWrite(boolean setViewport) {
      GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
      if (setViewport) {
         GlStateManager._viewport(0, 0, this.width, this.height);
      }
      if (!this.active) {
         stencilFramebuffers.add(this);
         this.active = true;
      }
   }

   public static void runTask(Runnable action) {
      performAction(Minecraft.getInstance().getMainRenderTarget(), action);
   }

   public static boolean isValid() {
      return !stencilFramebuffers.isEmpty();
   }

   public static void performAction(RenderTarget framebuffer, Runnable action) {
      RenderSystem.assertOnRenderThread();
      StencilFramebuffer stencilFramebuffer = INSTANCE;
      stencilFramebuffer.resize(framebuffer.width, framebuffer.height);
      int srcFbo = GlHelper.getFboId(framebuffer);
      blit(srcFbo, framebuffer.width, framebuffer.height, stencilFramebuffer.frameBufferId, stencilFramebuffer.width, stencilFramebuffer.height, 17664);
      stencilFramebuffer.bindWrite(true);
      action.run();
      stencilFramebuffer.unbindWrite();
      blit(stencilFramebuffer.frameBufferId, stencilFramebuffer.width, stencilFramebuffer.height, srcFbo, framebuffer.width, framebuffer.height, 17408);
      stencilFramebuffer.clear();
      GlHelper.bindWrite(framebuffer, false);
   }

   private static void blit(int srcFbo, int srcW, int srcH, int dstFbo, int dstW, int dstH, int mask) {
      GlStateManager._glBindFramebuffer(36008, srcFbo);
      GlStateManager._glBindFramebuffer(36009, dstFbo);
      GL30C.glBlitFramebuffer(0, 0, srcW, srcH, 0, 0, dstW, dstH, mask, 9728);
   }

   public void resize(int n, int n2) {
      if (this.width != n || this.height != n2 || this.frameBufferId < 0) {
         this.destroyBuffers();
         this.createBuffers(n, n2);
      }
   }

   public void clear() {
      GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
      GL11.glClearColor(1.0F, 1.0F, 1.0F, 0.0F);
      GL11.glClear(17664);
   }

   public void createBuffers(int n, int n2) {
      RenderSystem.assertOnRenderThread();
      int n3 = RenderSystem.getDevice().getMaxTextureSize();
      if (n > 0 && n <= n3 && n2 > 0 && n2 <= n3) {
         this.width = n;
         this.height = n2;
         this.frameBufferId = GlStateManager.glGenFramebuffers();
         GlStateManager._glBindFramebuffer(36160, this.frameBufferId);
         this.colorTextureId = GlStateManager._genTexture();
         GlStateManager._bindTexture(this.colorTextureId);
         GlStateManager._texParameter(3553, 10241, 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GlStateManager._texImage2D(3553, 0, 32856, n, n2, 0, 6408, 5121, null);
         GL30.glFramebufferTexture2D(36160, 36064, 3553, this.colorTextureId, 0);
         this.depthStencilRenderbuffer = GL30.glGenRenderbuffers();
         GL30.glBindRenderbuffer(36161, this.depthStencilRenderbuffer);
         GL30.glRenderbufferStorage(36161, 35056, n, n2);
         GL30.glFramebufferRenderbuffer(36160, 33306, 36161, this.depthStencilRenderbuffer);
         GL30.glBindRenderbuffer(36161, 0);
         int status = GL30.glCheckFramebufferStatus(36160);
         if (status != 36053) {
            throw new IllegalStateException("Stencil framebuffer incomplete: 0x" + Integer.toHexString(status));
         }
         this.clear();
         GlStateManager._glBindFramebuffer(36160, 0);
      } else {
         throw new IllegalArgumentException("Window " + n + "x" + n2 + " size out of bounds (max. size: " + n3 + ")");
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

      if (this.depthStencilRenderbuffer > -1) {
         GL30.glDeleteRenderbuffers(this.depthStencilRenderbuffer);
         this.depthStencilRenderbuffer = -1;
      }

      if (this.colorTextureId > -1) {
         GlStateManager._deleteTexture(this.colorTextureId);
         this.colorTextureId = -1;
      }

      this.width = -1;
      this.height = -1;
   }
}
