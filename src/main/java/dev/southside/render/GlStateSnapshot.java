package dev.southside.render;

import dev.southside.render.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.southside.patch.McAccess;
import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL33C;

public final class GlStateSnapshot {
   private final int glVersion;
   private final int[] activeTexture = new int[1];
   private final int[] currentProgram;
   private final int[] textureBinding;
   private final int[] samplerBinding;
   private final int[] arrayBufferBinding;
   private final int[] vertexArrayBinding;
   private final int[] polygonMode;
   private final int[] viewport;
   private final int[] scissorBox;
   private final int[] blendSrcRgb;
   private final int[] blendDstRgb;
   private final int[] blendSrcAlpha;
   private final int[] blendDstAlpha;
   private final int[] blendEquationRgb;
   private final int[] blendEquationAlpha;
   private final int drawFramebuffer;
   private final int readFramebuffer;
   private final int cullFaceMode;
   private final int frontFace;
   private final int stencilWriteMask;
   private final int unpackAlignment;
   private final int unpackRowLength;
   private final int unpackSkipPixels;
   private final int unpackSkipRows;
   private final int pixelUnpackBuffer;
   private final int pixelPackBuffer;
   private final int packAlignment;
   private final int packRowLength;
   private final int packSkipPixels;
   private final int packSkipRows;
   private final int uboBinding;
   private final int uboSlot0;
   private final long uboSlot0Start;
   private final long uboSlot0Size;
   private final ByteBuffer colorMask;
   private final boolean blendEnabled;
   private final boolean cullFaceEnabled;
   private final boolean depthTestEnabled;
   private final boolean stencilTestEnabled;
   private final boolean scissorTestEnabled;
   private final boolean primitiveRestartEnabled;
   private final boolean depthWriteEnabled;

   public GlStateSnapshot(int n) {
      this.currentProgram = new int[1];
      this.textureBinding = new int[1];
      this.samplerBinding = new int[1];
      this.arrayBufferBinding = new int[1];
      this.vertexArrayBinding = new int[1];
      this.polygonMode = new int[2];
      this.viewport = new int[4];
      this.scissorBox = new int[4];
      this.blendSrcRgb = new int[1];
      this.blendDstRgb = new int[1];
      this.blendSrcAlpha = new int[1];
      this.blendDstAlpha = new int[1];
      this.blendEquationRgb = new int[1];
      this.blendEquationAlpha = new int[1];
      this.colorMask = BufferUtils.createByteBuffer(4);
      this.glVersion = n;
      this.drawFramebuffer = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
      this.readFramebuffer = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
      GL11C.glGetIntegerv(GL13C.GL_ACTIVE_TEXTURE, this.activeTexture);
      GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
      GL11C.glGetIntegerv(GL20C.GL_CURRENT_PROGRAM, this.currentProgram);
      GL11C.glGetIntegerv(GL11C.GL_TEXTURE_BINDING_2D, this.textureBinding);
      if (n >= 330 || GL.getCapabilities().GL_ARB_sampler_objects) {
         GL11C.glGetIntegerv(GL33C.GL_SAMPLER_BINDING, this.samplerBinding);
      }

      GL11C.glGetIntegerv(GL15C.GL_ARRAY_BUFFER_BINDING, this.arrayBufferBinding);
      GL11C.glGetIntegerv(GL30C.GL_VERTEX_ARRAY_BINDING, this.vertexArrayBinding);
      if (n >= 200) {
         GL11C.glGetIntegerv(GL11C.GL_POLYGON_MODE, this.polygonMode);
      }

      GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, this.viewport);
      GL11C.glGetIntegerv(GL11C.GL_SCISSOR_BOX, this.scissorBox);
      GL11C.glGetIntegerv(GL14C.GL_BLEND_SRC_RGB, this.blendSrcRgb);
      GL11C.glGetIntegerv(GL14C.GL_BLEND_DST_RGB, this.blendDstRgb);
      GL11C.glGetIntegerv(GL14C.GL_BLEND_SRC_ALPHA, this.blendSrcAlpha);
      GL11C.glGetIntegerv(GL14C.GL_BLEND_DST_ALPHA, this.blendDstAlpha);
      GL11C.glGetIntegerv(GL20C.GL_BLEND_EQUATION_RGB, this.blendEquationRgb);
      GL11C.glGetIntegerv(GL20C.GL_BLEND_EQUATION_ALPHA, this.blendEquationAlpha);
      GL11C.glGetBooleanv(GL11C.GL_COLOR_WRITEMASK, this.colorMask);
      this.cullFaceMode = GL11C.glGetInteger(GL11C.GL_CULL_FACE_MODE);
      this.frontFace = GL11C.glGetInteger(GL11C.GL_FRONT_FACE);
      this.stencilWriteMask = GL11C.glGetInteger(GL11C.GL_STENCIL_WRITEMASK);
      this.unpackAlignment = GL11C.glGetInteger(GL11C.GL_UNPACK_ALIGNMENT);
      this.unpackRowLength = GL11C.glGetInteger(GL11C.GL_UNPACK_ROW_LENGTH);
      this.unpackSkipPixels = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_PIXELS);
      this.unpackSkipRows = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_ROWS);
      this.pixelUnpackBuffer = GL11C.glGetInteger(GL21C.GL_PIXEL_UNPACK_BUFFER_BINDING);
      this.pixelPackBuffer = GL11C.glGetInteger(GL21C.GL_PIXEL_PACK_BUFFER_BINDING);
      this.packAlignment = GL11C.glGetInteger(GL11C.GL_PACK_ALIGNMENT);
      this.packRowLength = GL11C.glGetInteger(GL11C.GL_PACK_ROW_LENGTH);
      this.packSkipPixels = GL11C.glGetInteger(GL11C.GL_PACK_SKIP_PIXELS);
      this.packSkipRows = GL11C.glGetInteger(GL11C.GL_PACK_SKIP_ROWS);
      this.uboBinding = GL11C.glGetInteger(GL31C.GL_UNIFORM_BUFFER_BINDING);
      this.uboSlot0 = GL30C.glGetIntegeri(GL31C.GL_UNIFORM_BUFFER_BINDING, 0);
      this.uboSlot0Start = GL32C.glGetInteger64i(GL31C.GL_UNIFORM_BUFFER_START, 0);
      this.uboSlot0Size = GL32C.glGetInteger64i(GL31C.GL_UNIFORM_BUFFER_SIZE, 0);
      this.blendEnabled = GL11C.glIsEnabled(GL11C.GL_BLEND);
      this.cullFaceEnabled = GL11C.glIsEnabled(GL11C.GL_CULL_FACE);
      this.depthTestEnabled = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
      this.stencilTestEnabled = GL11C.glIsEnabled(GL11C.GL_STENCIL_TEST);
      this.scissorTestEnabled = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);
      this.primitiveRestartEnabled = n >= 310 && GL11C.glIsEnabled(GL31C.GL_PRIMITIVE_RESTART);
      this.depthWriteEnabled = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK);
   }

   public void restore() {
      GL30C.glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, this.drawFramebuffer);
      GL30C.glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, this.readFramebuffer);
      syncMcFramebufferState(this.drawFramebuffer, this.readFramebuffer);
      GL20C.glUseProgram(this.currentProgram[0]);
      GL13C.glActiveTexture(GL13C.GL_TEXTURE0);
      GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, this.textureBinding[0]);
      if (this.glVersion >= 330 || GL.getCapabilities().GL_ARB_sampler_objects) {
         GL33C.glBindSampler(0, this.samplerBinding[0]);
      }

      GL13C.glActiveTexture(this.activeTexture[0]);
      GL30C.glBindVertexArray(this.vertexArrayBinding[0]);
      GL15C.glBindBuffer(GL15C.GL_ARRAY_BUFFER, this.arrayBufferBinding[0]);
      if (this.uboSlot0 != 0) {
         if (this.uboSlot0Size > 0L) {
            GL30C.glBindBufferRange(GL31C.GL_UNIFORM_BUFFER, 0, this.uboSlot0, this.uboSlot0Start, this.uboSlot0Size);
         } else {
            GL30C.glBindBufferBase(GL31C.GL_UNIFORM_BUFFER, 0, this.uboSlot0);
         }
      } else {
         GL30C.glBindBufferBase(GL31C.GL_UNIFORM_BUFFER, 0, 0);
      }

      GL15C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, this.uboBinding);
      GL20C.glBlendEquationSeparate(this.blendEquationRgb[0], this.blendEquationAlpha[0]);
      GL14C.glBlendFuncSeparate(this.blendSrcRgb[0], this.blendDstRgb[0], this.blendSrcAlpha[0], this.blendDstAlpha[0]);
      GL11C.glColorMask(this.colorMask.get(0) != 0, this.colorMask.get(1) != 0, this.colorMask.get(2) != 0, this.colorMask.get(3) != 0);
      GL11C.glCullFace(this.cullFaceMode);
      GL11C.glFrontFace(this.frontFace);
      GL11C.glStencilMask(this.stencilWriteMask);
      GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, this.pixelUnpackBuffer);
      GL15C.glBindBuffer(GL21C.GL_PIXEL_PACK_BUFFER, this.pixelPackBuffer);
      GL11C.glPixelStorei(GL11C.GL_UNPACK_ALIGNMENT, this.unpackAlignment);
      GL11C.glPixelStorei(GL11C.GL_UNPACK_ROW_LENGTH, this.unpackRowLength);
      GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_PIXELS, this.unpackSkipPixels);
      GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_ROWS, this.unpackSkipRows);
      GL11C.glPixelStorei(GL11C.GL_PACK_ALIGNMENT, this.packAlignment);
      GL11C.glPixelStorei(GL11C.GL_PACK_ROW_LENGTH, this.packRowLength);
      GL11C.glPixelStorei(GL11C.GL_PACK_SKIP_PIXELS, this.packSkipPixels);
      GL11C.glPixelStorei(GL11C.GL_PACK_SKIP_ROWS, this.packSkipRows);
      performAction(GL11C.GL_BLEND, this.blendEnabled);
      performAction(GL11C.GL_CULL_FACE, this.cullFaceEnabled);
      performAction(GL11C.GL_DEPTH_TEST, this.depthTestEnabled);
      performAction(GL11C.GL_STENCIL_TEST, this.stencilTestEnabled);
      performAction(GL11C.GL_SCISSOR_TEST, this.scissorTestEnabled);
      if (this.glVersion >= 310) {
         performAction(GL31C.GL_PRIMITIVE_RESTART, this.primitiveRestartEnabled);
      }

      if (this.glVersion >= 200) {
         GL11C.glPolygonMode(GL11C.GL_FRONT_AND_BACK, this.polygonMode[0]);
      }

      GL11C.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
      GL11C.glScissor(this.scissorBox[0], this.scissorBox[1], this.scissorBox[2], this.scissorBox[3]);
      GL11C.glDepthMask(this.depthWriteEnabled);
      syncMcTextureState(this.activeTexture[0], this.textureBinding[0]);
   }

   /** The game skips a bind it believes is current, so its cache has to follow the raw binds above. */
   private static void syncMcFramebufferState(int drawBinding, int readBinding) {
      if (!RenderSystem.isOnRenderThread()) {
         return;
      }

      Class<?> owner = com.mojang.renderpearl.backend.opengl.GlStateManager.class;
      Object state = GlStateManager.game();
      McAccess.setInt(owner, state, "writeFbo", drawBinding);
      McAccess.setInt(owner, state, "readFbo", readBinding);
   }

   private static void syncMcTextureState(int activeTexEnum, int tex0Binding) {
      if (!RenderSystem.isOnRenderThread()) {
         return;
      }
      try {
         // The game's state cache must match what was just restored with raw GL calls.
         Class<?> owner = com.mojang.renderpearl.backend.opengl.GlStateManager.class;
         Object state = GlStateManager.game();
         Object[] textures = McAccess.getObject(owner, state, "TEXTURES");
         if (textures != null && textures.length > 0 && textures[0] != null) {
            McAccess.setInt(textures[0], "binding", tex0Binding);
         }
         int unit = activeTexEnum - GL13C.GL_TEXTURE0;
         if (unit >= 0 && (textures == null || unit < textures.length)) {
            McAccess.setInt(owner, state, "activeTexture", unit);
         }
      } catch (Throwable ignored) {
      }
   }

   private static void performAction(int n, boolean flag) {
      if (flag) {
         GL11C.glEnable(n);
      } else {
         GL11C.glDisable(n);
      }
   }
}
