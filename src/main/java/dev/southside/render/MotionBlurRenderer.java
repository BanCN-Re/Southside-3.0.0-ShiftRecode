package dev.southside.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import java.nio.FloatBuffer;
import net.minecraft.client.CameraType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class MotionBlurRenderer {
   @SerializedName("history")
   private RenderTarget history;
   @SerializedName("world")
   private ClientLevel world;
   @SerializedName("camera")
   private Entity camera;
   @SerializedName("perspective")
   private CameraType perspective;
   @SerializedName("lastFrame")
   private long lastFrame;
   private int blitProgram = -1;
   private int blitSamplerLoc = -1;
   private int blitVao = -1;
   private static final long DEFAULT_LONG = 250000000L;

   public void performAction(RenderTarget framebuffer, ClientLevel world2, Entity entity, CameraType perspective2, double d) {
      int textureWidth = framebuffer.width;
      int textureHeight = framebuffer.height;
      if (textureWidth > 0 && textureHeight > 0) {
         long now = System.nanoTime();
         long l = now - this.lastFrame;
         boolean flag = this.history != null && this.history.width == textureWidth && this.history.height == textureHeight;
         boolean flag2 = flag && this.lastFrame != 0L && l > 0L && l <= DEFAULT_LONG && this.world == world2 && this.camera == entity && this.perspective == perspective2;
         GlStateTracker.pushState();

         try (MemoryStack stack = MemoryStack.stackPush()) {
            try {
               GlStateManager._disableScissorTest();
               if (!flag) {
                  if (this.history == null) {
                     this.history = new TextureTarget("Southside MotionBlur", textureWidth, textureHeight, false);
                  } else {
                     this.history.resize(textureWidth, textureHeight);
                  }
               }

               if (flag2) {
                  GlHelper.bindWrite(framebuffer, true);
                  this.render((float)Math.exp(-Math.log(2.0) * l / (d * 1000000.0)), stack);
               }

               GlHelper.blit(framebuffer, this.history, 16384, 9728);
               this.world = world2;
               this.camera = entity;
               this.perspective = perspective2;
               this.lastFrame = now;
            } finally {
               GlHelper.bindWrite(framebuffer, true);
            }
         } finally {
            GlStateTracker.performAction();
         }
      } else {
         this.performAction();
      }
   }

   private void ensureBlitProgram() {
      if (this.blitProgram != -1) {
         return;
      }
      String vsh = """
         #version 150
         out vec2 texCoord;
         void main() {
             vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
             gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
             texCoord = uv;
         }
         """;
      String fsh = """
         #version 150
         uniform sampler2D InSampler;
         in vec2 texCoord;
         out vec4 fragColor;
         void main() {
             fragColor = texture(InSampler, texCoord);
         }
         """;
      this.blitProgram = GlHelper.compileProgram(vsh, fsh);
      this.blitSamplerLoc = GL20C.glGetUniformLocation(this.blitProgram, "InSampler");
      this.blitVao = GlStateManager._glGenVertexArrays();
   }

   private void render(float f, MemoryStack stack) {
      this.ensureBlitProgram();
      int prevProgram = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
      int prevVao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
      int prevActiveTex = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE);
      GlStateManager._activeTexture(GL13C.GL_TEXTURE0);
      int prevSampler0 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
      FloatBuffer buffer = stack.mallocFloat(4);
      GL11C.glGetFloatv(32773, buffer);
      int n = GL11C.glGetInteger(32969);
      int n2 = GL11C.glGetInteger(32968);
      int n3 = GL11C.glGetInteger(32971);
      int n4 = GL11C.glGetInteger(32970);
      int n5 = GL11C.glGetInteger(32777);
      int n6 = GL11C.glGetInteger(34877);

      try {
         GlStateManager._disableDepthTest();
         GlStateManager._disableCull();
         GlStateManager._enableBlend();
         GL20C.glBlendEquationSeparate(32774, 32774);
         GL14C.glBlendColor(0.0F, 0.0F, 0.0F, f);
         GlStateManager._blendFuncSeparate(32771, 32772, 0, 1);
         GlStateManager._glUseProgram(this.blitProgram);
         GlStateManager._activeTexture(GL13C.GL_TEXTURE0);
         GL33C.glBindSampler(0, 0);
         GlStateManager._bindTexture(GlHelper.getColorTexId(this.history));
         GlStateManager._glUniform1i(this.blitSamplerLoc, 0);
         GlStateManager._glBindVertexArray(this.blitVao);
         GlStateManager._drawArrays(4, 0, 3);
      } finally {
         GlStateManager._activeTexture(GL13C.GL_TEXTURE0);
         GL33C.glBindSampler(0, prevSampler0);
         GlStateManager._activeTexture(prevActiveTex);
         GlStateManager._glBindVertexArray(prevVao);
         GlStateManager._glUseProgram(prevProgram);
         GlStateManager._blendFuncSeparate(n, n2, n3, n4);
         GL20C.glBlendEquationSeparate(n5, n6);
         GL14C.glBlendColor(buffer.get(0), buffer.get(1), buffer.get(2), buffer.get(3));
      }
   }

   public void performAction() {
      this.world = null;
      this.camera = null;
      this.lastFrame = 0L;
   }

   public boolean isValid() {
      this.performAction();
      if (this.history == null) {
         return false;
      }

      this.history.destroyBuffers();
      this.history = null;
      return true;
   }
}
