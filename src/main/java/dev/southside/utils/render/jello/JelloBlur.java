package dev.southside.utils.render.jello;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import dev.southside.render.GlHelper;
import dev.southside.utils.IMinecraft;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

public class JelloBlur implements IMinecraft {
   public static ShaderUtil kawaseDown = new ShaderUtil("kawaseDown");
   public static ShaderUtil kawaseUp = new ShaderUtil("kawaseUp");
   public static RenderTarget framebuffer = new TextureTarget("Southside JelloBlur", 1, 1, false);
   public static int count;
   public static final List<RenderTarget> framebufferList = new ArrayList<>();

   public static void alphaFunc(float f) {
      GL11.glAlphaFunc(516, (float)(f * 0.01));
   }

   public static boolean isValid(RenderTarget framebuffer2) {
      return framebuffer2 == null || framebuffer2.width != mc.getWindow().getScreenWidth() || framebuffer2.height != mc.getWindow().getScreenHeight();
   }

   public static void startBlend() {
      GL11.glDisable(3008);
      GL11.glEnable(3042);
      GL11.glBlendFunc(770, 771);
   }

   public static void renderFBO(RenderTarget framebuffer2, int n, ShaderUtil shaderUtil, float f) {
      GlHelper.clear(framebuffer2);
      GlHelper.bindWrite(framebuffer2, false);
      shaderUtil.useProgram();
      GlStateManager._bindTexture(n);
      if (shaderUtil == kawaseUp) {
         shaderUtil.setFloat("Radius", f);
      }

      shaderUtil.setFloat("offset", f, f);
      shaderUtil.setInt("inTexture", 0);
      shaderUtil.setInt("check", 0);
      shaderUtil.setFloat("halfpixel", 1.0F / framebuffer2.width, 1.0F / framebuffer2.height);
      shaderUtil.setInt("iResolution", framebuffer2.width, framebuffer2.height);
      ShaderUtil.drawQuads();
      shaderUtil.useProgramEx();
   }

   public static void setProgress(float f) {
      for (RenderTarget framebuffer2 : framebufferList) {
         framebuffer2.destroyBuffers();
      }

      framebufferList.clear();
      framebufferList.add(framebuffer = getFramebuffer(null));

      for (int i = 1; i <= f; i++) {
         int w = Math.max(1, (int)(mc.getWindow().getScreenWidth() / Math.pow(2.0, i)));
         int h = Math.max(1, (int)(mc.getWindow().getScreenHeight() / Math.pow(2.0, i)));
         TextureTarget simpleFramebuffer = new TextureTarget("Southside JelloBlur " + i, w, h, false);
         GlStateManager._bindTexture(GlHelper.getColorTexId(simpleFramebuffer));
         GlStateManager._texParameter(3553, 10241, 9729);
         GlStateManager._texParameter(3553, 10240, 9729);
         GL11.glTexParameteri(3553, 10242, 33648);
         GL11.glTexParameteri(3553, 10243, 33648);
         GlStateManager._bindTexture(0);
         framebufferList.add(simpleFramebuffer);
      }
   }

   public static RenderTarget createFrameBuffer(RenderTarget framebuffer2, boolean flag) {
      if (isValid(framebuffer2) && mc.getWindow().getScreenWidth() != 0 && mc.getWindow().getScreenHeight() != 0) {
         if (framebuffer2 != null) {
            framebuffer2.destroyBuffers();
         }

         return new TextureTarget("Southside JelloBlur", mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight(), flag);
      } else {
         return framebuffer2;
      }
   }

   public static RenderTarget getFramebuffer(RenderTarget framebuffer2) {
      return createFrameBuffer(framebuffer2, false);
   }

   public static void renderRectBlur(float f, float f2, float f3, float f4, int n, int n2, float f5) {
      if (mc.getWindow().getScreenWidth() != 0
         && mc.getWindow().getScreenHeight() != 0
         && (count != n2 || framebuffer.width != mc.getWindow().getScreenWidth() || framebuffer.height != mc.getWindow().getScreenHeight())) {
         setProgress(n2);
         count = n2;
      }

      int n3 = (int)(f * mc.getWindow().getGuiScale());
      int n4 = (int)((int)(mc.getWindow().getScreenHeight() - f4 * mc.getWindow().getGuiScale()) - f2 * mc.getWindow().getGuiScale());

      try {
         renderFBO(framebufferList.get(1), GlHelper.getColorTexId(mc.getMainRenderTarget()), kawaseDown, f5);
      } catch (IndexOutOfBoundsException e) {
      }

      GL11.glPushMatrix();
      GL11.glEnable(3089);
      GL11.glScissor(n3, n4, (int)(f3 * mc.getWindow().getGuiScale()), (int)(f4 * mc.getWindow().getGuiScale()));
      RenderTarget framebuffer2 = framebufferList.get(0);
      GlHelper.clear(framebuffer2);
      GlHelper.bindWrite(framebuffer2, false);
      kawaseUp.useProgram();
      kawaseUp.setFloat("offset", f5, f5);
      kawaseUp.setInt("inTexture", 0);
      kawaseUp.setInt("check", 1);
      kawaseUp.setFloat("Radius", f5);
      kawaseUp.setInt("textureToCheck", 16);
      kawaseUp.setFloat("halfpixel", 1.0F / framebuffer2.width, 1.0F / framebuffer2.height);
      kawaseUp.setInt("iResolution", framebuffer2.width, framebuffer2.height);
      GL13.glActiveTexture(34000);
      GlStateManager._bindTexture(n);
      GL13.glActiveTexture(33984);
      GlStateManager._bindTexture(GlHelper.getColorTexId(framebufferList.get(1)));
      ShaderUtil.drawQuads();
      kawaseUp.useProgramEx();
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      GlStateManager._disableBlend();
      GlStateManager._bindTexture(0);
      GL11.glDisable(3089);
      GL11.glPopMatrix();

      GL11.glPushMatrix();
      GL11.glEnable(3089);
      GL11.glScissor(n3, n4, (int)(f3 * mc.getWindow().getGuiScale()), (int)(f4 * mc.getWindow().getGuiScale()));
      GlHelper.bindWrite(mc.getMainRenderTarget(), true);
      GlStateManager._bindTexture(GlHelper.getColorTexId(framebufferList.get(0)));
      alphaFunc(0.0F);
      startBlend();
      ShaderUtil.drawQuads();
      GlStateManager._bindTexture(0);
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      GlStateManager._disableBlend();
      GlStateManager._bindTexture(0);
      GL11.glDisable(3089);
      GL11.glPopMatrix();
   }
}
