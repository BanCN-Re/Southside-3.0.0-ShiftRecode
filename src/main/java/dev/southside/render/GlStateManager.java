package dev.southside.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import dev.southside.patch.McAccess;
import java.nio.ByteBuffer;
import java.util.List;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;

/**
 * The raw OpenGL calls the client draws with. State the game caches goes through the device's own
 * state manager so its cache stays truthful; everything else calls LWJGL directly.
 * A patch on PreferredGraphicsApi makes the game pick the OpenGL backend; hot attach checks for it instead.
 * The device class is package-private, so it is reached by reflection: hot attach cannot widen access.
 */
public final class GlStateManager {
   private GlStateManager() {
   }

   private static com.mojang.renderpearl.backend.opengl.GlStateManager stateManager;

   private static Object device() {
      return McAccess.getObject(FrontendGpuDevice.class, RenderSystem.getDevice(), "backend");
   }

   /** The game's own state cache; the device lives as long as the game does. */
   static com.mojang.renderpearl.backend.opengl.GlStateManager game() {
      com.mojang.renderpearl.backend.opengl.GlStateManager manager = stateManager;
      if (manager == null) {
         manager = stateManager = McAccess.invoke0(device(), "stateManager");
      }
      return manager;
   }

   static int framebufferId(FrameBufferAttachment color, FrameBufferAttachment depth) {
      Object device = device();
      FrameBufferCache cache = McAccess.invoke0(device, "frameBufferCache");
      DirectStateAccess access = McAccess.invoke0(device, "directStateAccess");
      return cache.getFbo(access, List.of(color), depth);
   }

   public static void _enableBlend() {
      game()._enableBlend(0);
   }

   public static void _disableBlend() {
      game()._disableBlend(0);
   }

   public static void _blendFuncSeparate(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
      game()._blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
   }

   public static void _enableDepthTest() {
      game()._enableDepthTest();
   }

   public static void _disableDepthTest() {
      game()._disableDepthTest();
   }

   public static void _depthFunc(int func) {
      game()._depthFunc(func);
   }

   public static void _colorMask(boolean red, boolean green, boolean blue, boolean alpha) {
      game()._colorMask((red ? 1 : 0) | (green ? 2 : 0) | (blue ? 4 : 0) | (alpha ? 8 : 0));
   }

   public static void _depthMask(boolean mask) {
      game()._depthMask(mask);
   }

   public static void _enableCull() {
      game()._enableCull();
   }

   public static void _disableCull() {
      game()._disableCull();
   }

   public static void _enableScissorTest() {
      game()._enableScissorTest();
   }

   public static void _disableScissorTest() {
      game()._disableScissorTest();
   }

   public static void _activeTexture(int unit) {
      game()._activeTexture(unit);
   }

   public static void _bindTexture(int texture) {
      game()._bindTexture(texture);
   }

   public static int _genTexture() {
      return game()._genTexture();
   }

   public static void _deleteTexture(int texture) {
      game()._deleteTexture(texture);
   }

   public static void _texParameter(int target, int name, int value) {
      GL11C.glTexParameteri(target, name, value);
   }

   public static void _texImage2D(int target, int level, int internalFormat, int width, int height, int border, int format, int type, ByteBuffer pixels) {
      GL11C.glTexImage2D(target, level, internalFormat, width, height, border, format, type, pixels);
   }

   public static void _viewport(int x, int y, int width, int height) {
      GL11C.glViewport(x, y, width, height);
   }

   public static int glGenFramebuffers() {
      return GL30C.glGenFramebuffers();
   }

   public static void _glBindFramebuffer(int target, int framebuffer) {
      game()._glBindFramebuffer(target, framebuffer);
   }

   public static void _glDeleteFramebuffers(int framebuffer) {
      game()._glDeleteFramebuffers(framebuffer);
   }

   public static void _glBlitFrameBuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter) {
      GL30C.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
   }

   public static int _glGenBuffers() {
      return GL15C.glGenBuffers();
   }

   public static void _glBindBuffer(int target, int buffer) {
      GL15C.glBindBuffer(target, buffer);
   }

   public static void _glBufferData(int target, ByteBuffer data, int usage) {
      GL15C.glBufferData(target, data, usage);
   }

   public static int _glGenVertexArrays() {
      return GL30C.glGenVertexArrays();
   }

   public static void _glBindVertexArray(int vertexArray) {
      GL30C.glBindVertexArray(vertexArray);
   }

   public static void _enableVertexAttribArray(int index) {
      GL20C.glEnableVertexAttribArray(index);
   }

   public static void _vertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long offset) {
      GL20C.glVertexAttribPointer(index, size, type, normalized, stride, offset);
   }

   public static void _vertexAttribIPointer(int index, int size, int type, int stride, long offset) {
      GL30C.glVertexAttribIPointer(index, size, type, stride, offset);
   }

   public static void _drawArrays(int mode, int first, int count) {
      GL11C.glDrawArrays(mode, first, count);
   }

   public static void _drawElements(int mode, int count, int type, long offset) {
      GL11C.glDrawElements(mode, count, type, offset);
   }

   public static void _glUseProgram(int program) {
      GL20C.glUseProgram(program);
   }

   public static void _glUniform1i(int location, int value) {
      GL20C.glUniform1i(location, value);
   }

   public static int glCreateShader(int type) {
      return GL20C.glCreateShader(type);
   }

   public static void glShaderSource(int shader, String source) {
      GL20C.glShaderSource(shader, source);
   }

   public static void glCompileShader(int shader) {
      GL20C.glCompileShader(shader);
   }

   public static int glGetShaderi(int shader, int name) {
      return GL20C.glGetShaderi(shader, name);
   }

   public static String glGetShaderInfoLog(int shader, int maxLength) {
      return GL20C.glGetShaderInfoLog(shader, maxLength);
   }

   public static void glDeleteShader(int shader) {
      GL20C.glDeleteShader(shader);
   }

   public static int glCreateProgram() {
      return GL20C.glCreateProgram();
   }

   public static void glAttachShader(int program, int shader) {
      GL20C.glAttachShader(program, shader);
   }

   public static void glLinkProgram(int program) {
      GL20C.glLinkProgram(program);
   }

   public static int glGetProgrami(int program, int name) {
      return GL20C.glGetProgrami(program, name);
   }

   public static String glGetProgramInfoLog(int program, int maxLength) {
      return GL20C.glGetProgramInfoLog(program, maxLength);
   }

   public static void glDeleteProgram(int program) {
      GL20C.glDeleteProgram(program);
   }
}
