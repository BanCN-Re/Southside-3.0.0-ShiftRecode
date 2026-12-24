package dev.southside.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

/**
 * The main target's colour texture paired with a stencil buffer of our own, for NanoVG. The game's
 * depth buffer has no stencil aspect.
 */
public final class OverlayFramebuffer {
   private static int framebuffer = -1;
   private static int stencil = -1;
   private static int colorTexture;
   private static int width;
   private static int height;

   private OverlayFramebuffer() {
   }

   /** Binds it over {@code target} with a cleared stencil buffer. Returns false if there is nothing to bind. */
   public static boolean bind(RenderTarget target) {
      int color = GlHelper.getColorTexId(target);
      if (color == 0) {
         return false;
      }

      if (framebuffer == -1) {
         framebuffer = GL30C.glGenFramebuffers();
         stencil = GL30C.glGenRenderbuffers();
      }

      GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, framebuffer);
      if (color != colorTexture || target.width != width || target.height != height) {
         colorTexture = color;
         width = target.width;
         height = target.height;
         GL30C.glBindRenderbuffer(GL30C.GL_RENDERBUFFER, stencil);
         GL30C.glRenderbufferStorage(GL30C.GL_RENDERBUFFER, GL30C.GL_DEPTH24_STENCIL8, width, height);
         GL30C.glBindRenderbuffer(GL30C.GL_RENDERBUFFER, 0);
         GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, color, 0);
         GL30C.glFramebufferRenderbuffer(GL30C.GL_FRAMEBUFFER, GL30C.GL_DEPTH_STENCIL_ATTACHMENT, GL30C.GL_RENDERBUFFER, stencil);
         int status = GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER);
         if (status != GL30C.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Overlay framebuffer incomplete: 0x" + Integer.toHexString(status));
         }
      }

      GL11C.glViewport(0, 0, width, height);
      GL11C.glDisable(GL11C.GL_SCISSOR_TEST);
      GL11C.glClearStencil(0);
      GL11C.glStencilMask(0xFF);
      GL11C.glClear(GL11C.GL_STENCIL_BUFFER_BIT);
      return true;
   }
}
