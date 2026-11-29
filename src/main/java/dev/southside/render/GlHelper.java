package dev.southside.render;

import com.mojang.blaze3d.opengl.GlConst;
import com.mojang.blaze3d.opengl.GlDevice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuDevice;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuTexture;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class GlHelper {
   private static int colorProgram = -1;
   private static int colorProjLoc = -1;
   private static int colorMvLoc = -1;

   private static int texColorProgram = -1;
   private static int texColorProjLoc = -1;
   private static int texColorMvLoc = -1;
   private static int texColorSamplerLoc = -1;

   private static int immediateVao = -1;
   private static int immediateVbo = -1;
   private static int immediateIbo = -1;

   private GlHelper() {
   }

   public static GpuTexture unwrapTexture(GpuTexture texture) {
      while (texture instanceof ValidationGpuTexture v) {
         texture = v.getRealTexture();
      }
      return texture;
   }

   public static GpuDevice unwrapDevice(GpuDevice device) {
      while (device instanceof ValidationGpuDevice v) {
         device = v.getRealDevice();
      }
      return device;
   }

   public static int getGlId(AbstractTexture texture) {
      if (texture == null) {
         return 0;
      }
      return unwrapTexture(texture.getTexture()) instanceof GlTexture gl ? gl.glId() : 0;
   }

   public static int getGlId(Identifier textureId) {
      if (textureId == null) {
         return 0;
      }
      AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(textureId);
      return getGlId(texture);
   }

   public static int getColorTexId(RenderTarget target) {
      if (target == null || target.getColorTexture() == null) {
         return 0;
      }
      return unwrapTexture(target.getColorTexture()) instanceof GlTexture gl ? gl.glId() : 0;
   }

   public static int getDepthTexId(RenderTarget target) {
      if (target == null || target.getDepthTexture() == null) {
         return 0;
      }
      return unwrapTexture(target.getDepthTexture()) instanceof GlTexture gl ? gl.glId() : 0;
   }

   public static int getFboId(RenderTarget target) {
      if (target == null) {
         return 0;
      }
      GpuTexture colorTex = unwrapTexture(target.getColorTexture());
      if (!(colorTex instanceof GlTexture gl)) {
         return 0;
      }
      GpuDevice dev = unwrapDevice(RenderSystem.getDevice());
      if (!(dev instanceof GlDevice glDevice)) {
         return 0;
      }
      GpuTexture depthTex = unwrapTexture(target.getDepthTexture());
      return gl.getFbo(glDevice.directStateAccess(), depthTex);
   }

   public static void bindWrite(RenderTarget target, boolean setViewport) {
      if (target == null) {
         GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
         return;
      }
      GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, getFboId(target));
      if (setViewport) {
         GlStateManager._viewport(0, 0, target.width, target.height);
      }
   }

   public static void unbindWrite() {
      GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
   }

   public static void clear(RenderTarget target) {
      if (target == null || target.getColorTexture() == null) {
         return;
      }
      if (target.useDepth && target.getDepthTexture() != null) {
         RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), 0, target.getDepthTexture(), 1.0);
      } else {
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(target.getColorTexture(), 0);
      }
   }

   public static void blit(RenderTarget src, RenderTarget dst, int mask, int filter) {
      GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, getFboId(src));
      GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, getFboId(dst));
      GlStateManager._glBlitFrameBuffer(0, 0, src.width, src.height, 0, 0, dst.width, dst.height, mask, filter);
   }

   public static void setupVertexAttributes(VertexFormat vertexFormat) {
      int stride = vertexFormat.getVertexSize();
      List<VertexFormatElement> elements = vertexFormat.getElements();
      for (int i = 0; i < elements.size(); i++) {
         VertexFormatElement element = elements.get(i);
         GlStateManager._enableVertexAttribArray(i);
         int offset = vertexFormat.getOffset(element);
         switch (element.usage()) {
            case POSITION, GENERIC, UV -> {
               if (element.type() == VertexFormatElement.Type.FLOAT) {
                  GlStateManager._vertexAttribPointer(i, element.count(), GlConst.toGl(element.type()), false, stride, offset);
               } else {
                  GlStateManager._vertexAttribIPointer(i, element.count(), GlConst.toGl(element.type()), stride, offset);
               }
            }
            case NORMAL, COLOR -> GlStateManager._vertexAttribPointer(i, element.count(), GlConst.toGl(element.type()), true, stride, offset);
         }
      }
   }

   public static Matrix4f getGuiOrthoProjection() {
      var window = Minecraft.getInstance().getWindow();
      float width = Math.max(1.0F, (float)window.getWidth() / (float)window.getGuiScale());
      float height = Math.max(1.0F, (float)window.getHeight() / (float)window.getGuiScale());
      return new Matrix4f().ortho(0.0F, width, height, 0.0F, -1000.0F, 1000.0F);
   }

   public static void drawMesh(MeshData meshData, boolean textured, Matrix4f projection, Matrix4f modelView) {
      if (meshData == null) {
         return;
      }
      try {
         MeshData.DrawState drawState = meshData.drawState();
         int indexCount = drawState.indexCount();
         if (indexCount <= 0) {
            return;
         }

         ensureImmediateProgram(textured);
         if (immediateVao == -1) {
            immediateVao = GlStateManager._glGenVertexArrays();
            immediateVbo = GlStateManager._glGenBuffers();
            immediateIbo = GlStateManager._glGenBuffers();
         }

         int prevDrawFbo = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
         int prevReadFbo = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
         boolean reboundFbo = false;
         if (prevDrawFbo == 0) {
            RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
            if (mainTarget != null) {
               bindWrite(mainTarget, true);
               reboundFbo = true;
            }
         }

         int prevProgram = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
         int prevVao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
         int prevVbo = GL11C.glGetInteger(GL20C.GL_ARRAY_BUFFER_BINDING);
         int prevIbo = prevVao != 0 ? GL11C.glGetInteger(GL20C.GL_ELEMENT_ARRAY_BUFFER_BINDING) : 0;
         int prevActiveTex = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE);
         int prevSampler0 = 0;
         if (textured) {
            GlStateManager._activeTexture(GL13C.GL_TEXTURE0);
            prevSampler0 = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
            GL33C.glBindSampler(0, 0);
         }

         int prog = textured ? texColorProgram : colorProgram;
         try {
            GlStateManager._glUseProgram(prog);

            try (MemoryStack stack = MemoryStack.stackPush()) {
               var matBuf = stack.mallocFloat(16);
               projection.get(matBuf);
               GL20C.glUniformMatrix4fv(textured ? texColorProjLoc : colorProjLoc, false, matBuf);
               modelView.get(matBuf);
               GL20C.glUniformMatrix4fv(textured ? texColorMvLoc : colorMvLoc, false, matBuf);
            }
            if (textured) {
               GlStateManager._glUniform1i(texColorSamplerLoc, 0);
            }

            GlStateManager._glBindVertexArray(immediateVao);
            ByteBuffer vertexBuffer = meshData.vertexBuffer();
            GlStateManager._glBindBuffer(34962, immediateVbo);
            GlStateManager._glBufferData(34962, vertexBuffer, 35048);
            setupVertexAttributes(drawState.format());

            ByteBuffer indexBuffer = meshData.indexBuffer();
            if (indexBuffer != null) {
               GlStateManager._glBindBuffer(34963, immediateIbo);
               GlStateManager._glBufferData(34963, indexBuffer, 35048);
               GlStateManager._drawElements(GlConst.toGl(drawState.mode()), indexCount, GlConst.toGl(drawState.indexType()), 0L);
            } else {
               var seq = RenderSystem.getSequentialBuffer(drawState.mode());
               if (drawState.mode() == VertexFormat.Mode.QUADS) {
                  int vertexCount = drawState.vertexCount();
                  int quadCount = vertexCount / 4;
                  int quadIndices = quadCount * 6;
                  if (quadIndices > 0) {
                     try (MemoryStack idxStack = MemoryStack.stackPush()) {
                        ByteBuffer idxBuf = idxStack.malloc(quadIndices * 4);
                        for (int q = 0; q < quadCount; q++) {
                           int base = q * 4;
                           idxBuf.putInt(base).putInt(base + 1).putInt(base + 2);
                           idxBuf.putInt(base + 2).putInt(base + 3).putInt(base);
                        }
                        idxBuf.flip();
                        GlStateManager._glBindBuffer(34963, immediateIbo);
                        GlStateManager._glBufferData(34963, idxBuf, 35048);
                     }
                     GlStateManager._drawElements(GL11C.GL_TRIANGLES, quadIndices, GL11C.GL_UNSIGNED_INT, 0L);
                  }
               } else {
                  GlStateManager._drawArrays(GlConst.toGl(drawState.mode()), 0, drawState.vertexCount());
               }
            }
         } finally {
            if (textured) {
               GlStateManager._activeTexture(GL13C.GL_TEXTURE0);
               GL33C.glBindSampler(0, prevSampler0);
               GlStateManager._activeTexture(prevActiveTex);
            }
            GlStateManager._glBindVertexArray(prevVao);
            GlStateManager._glBindBuffer(34962, prevVbo);
            if (prevVao != 0) {
               GlStateManager._glBindBuffer(34963, prevIbo);
            }
            GlStateManager._glUseProgram(prevProgram);
            if (reboundFbo) {
               GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
               GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, prevReadFbo);
            }
         }
      } finally {
         meshData.close();
      }
   }

   private static void ensureImmediateProgram(boolean textured) {
      if (textured && texColorProgram != -1) {
         return;
      }
      if (!textured && colorProgram != -1) {
         return;
      }

      String vsh = textured
         ? """
           #version 150
           in vec3 Position;
           in vec2 UV0;
           in vec4 Color;
           uniform mat4 ProjMat;
           uniform mat4 ModelViewMat;
           out vec2 texCoord0;
           out vec4 vertexColor;
           void main() {
               gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
               texCoord0 = UV0;
               vertexColor = Color;
           }
           """
         : """
           #version 150
           in vec3 Position;
           in vec4 Color;
           uniform mat4 ProjMat;
           uniform mat4 ModelViewMat;
           out vec4 vertexColor;
           void main() {
               gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
               vertexColor = Color;
           }
           """;

      String fsh = textured
         ? """
           #version 150
           uniform sampler2D Sampler0;
           in vec2 texCoord0;
           in vec4 vertexColor;
           out vec4 fragColor;
           void main() {
               vec4 color = texture(Sampler0, texCoord0) * vertexColor;
               if (color.a == 0.0) discard;
               fragColor = color;
           }
           """
         : """
           #version 150
           in vec4 vertexColor;
           out vec4 fragColor;
           void main() {
               if (vertexColor.a == 0.0) discard;
               fragColor = vertexColor;
           }
           """;

      int prog = compileProgram(vsh, fsh);
      if (textured) {
         texColorProgram = prog;
         texColorProjLoc = GL20C.glGetUniformLocation(prog, "ProjMat");
         texColorMvLoc = GL20C.glGetUniformLocation(prog, "ModelViewMat");
         texColorSamplerLoc = GL20C.glGetUniformLocation(prog, "Sampler0");
      } else {
         colorProgram = prog;
         colorProjLoc = GL20C.glGetUniformLocation(prog, "ProjMat");
         colorMvLoc = GL20C.glGetUniformLocation(prog, "ModelViewMat");
      }
   }

   public static int compileProgram(String vertexSrc, String fragmentSrc) {
      int vs = GlStateManager.glCreateShader(35633);
      GlStateManager.glShaderSource(vs, vertexSrc);
      GlStateManager.glCompileShader(vs);
      if (GlStateManager.glGetShaderi(vs, 35713) == 0) {
         String log = GlStateManager.glGetShaderInfoLog(vs, 4096);
         GlStateManager.glDeleteShader(vs);
         throw new IllegalStateException("Vertex shader compile failed: " + log);
      }

      int fs = GlStateManager.glCreateShader(35632);
      GlStateManager.glShaderSource(fs, fragmentSrc);
      GlStateManager.glCompileShader(fs);
      if (GlStateManager.glGetShaderi(fs, 35713) == 0) {
         String log = GlStateManager.glGetShaderInfoLog(fs, 4096);
         GlStateManager.glDeleteShader(vs);
         GlStateManager.glDeleteShader(fs);
         throw new IllegalStateException("Fragment shader compile failed: " + log);
      }

      int prog = GlStateManager.glCreateProgram();
      GlStateManager.glAttachShader(prog, vs);
      GlStateManager.glAttachShader(prog, fs);
      GlStateManager.glLinkProgram(prog);
      GlStateManager.glDeleteShader(vs);
      GlStateManager.glDeleteShader(fs);
      if (GlStateManager.glGetProgrami(prog, 35714) == 0) {
         String log = GlStateManager.glGetProgramInfoLog(prog, 4096);
         GlStateManager.glDeleteProgram(prog);
         throw new IllegalStateException("Shader program link failed: " + log);
      }
      return prog;
   }
}
