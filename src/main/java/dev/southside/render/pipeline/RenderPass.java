package dev.southside.render.pipeline;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.southside.render.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.southside.render.GlHelper;
import dev.southside.render.ProjectionUtils;
import dev.southside.render.ShaderUniform;
import dev.southside.render.ShaderProgram;
import dev.southside.render.UniformBufferObject;
import dev.southside.render.shader.ShaderFactory;
import dev.southside.utils.IMinecraft;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL45C;
import org.lwjgl.system.MemoryUtil;

public class RenderPass {
   public final int vertexBufferId;
   public final int indexBufferId;
   public final int vaoId;
   public ByteBuffer vertexData;
   public ByteBuffer indexData;
   public final VertexFormat vertexFormat;
   public final PrimitiveTopology drawMode;
   public ShaderProgram shader;
   public Matrix4f modelViewMatrix;
   public RenderTarget framebuffer;
   public Matrix4f projectionMatrix;
   public boolean skipUniformSetup;
   public FloatBuffer modelViewBuffer;
   public static FloatBuffer modelView;
   public static FloatBuffer proj;
   public static long timestamp;

   public RenderPass(VertexFormat vertexFormat2, PrimitiveTopology drawMode2) {
      super();
      this.vertexFormat = vertexFormat2;
      this.drawMode = drawMode2;
      this.vertexBufferId = GlStateManager._glGenBuffers();
      this.indexBufferId = GlStateManager._glGenBuffers();
      this.vaoId = GlStateManager._glGenVertexArrays();
      int prevVao = GL45C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
      int prevVbo = GL45C.glGetInteger(GL15C.GL_ARRAY_BUFFER_BINDING);
      int prevEbo = prevVao != 0 ? GL45C.glGetInteger(GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING) : 0;
      try {
         GlStateManager._glBindVertexArray(this.vaoId);
         GlStateManager._glBindBuffer(34962, this.vertexBufferId);
         GlStateManager._glBindBuffer(34963, this.indexBufferId);
         GlHelper.setupVertexAttributes(vertexFormat2);
      } finally {
         GlStateManager._glBindVertexArray(prevVao);
         GlStateManager._glBindBuffer(34962, prevVbo);
         if (prevVao != 0) {
            GlStateManager._glBindBuffer(34963, prevEbo);
         }
      }
   }

   public void setShader(ShaderProgram program) {
      this.shader = program;
   }

   public ShaderProgram getShader() {
      return this.shader;
   }

   public void setProjectionMatrix(Matrix4f matrix) {
      this.projectionMatrix = matrix;
   }

   public void setModelViewMatrix(Matrix4f matrix) {
      this.modelViewMatrix = matrix;
   }

   public void setFramebuffer(RenderTarget framebuffer2) {
      this.framebuffer = framebuffer2;
   }

   public int computeInt(RenderTarget framebuffer2) {
      return GlHelper.getFboId(framebuffer2);
   }

   public void performAction() {
      this.skipUniformSetup = true;
   }

   public void setVertexData(ByteBuffer buffer) {
      this.vertexData = buffer;
   }

   public void setIndexData(ByteBuffer buffer) {
      this.indexData = buffer;
   }

   public void onKeyTyped(int n) {
      if (this.shader == null || n <= 0 || this.vertexData == null || this.indexData == null) {
         return;
      }

      int prevProgram = GL45C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
      int prevVao = GL45C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING);
      int prevVbo = GL45C.glGetInteger(GL15C.GL_ARRAY_BUFFER_BINDING);
      int prevEbo = prevVao != 0 ? GL45C.glGetInteger(GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING) : 0;
      boolean useUbo = this.shader.isValid();
      int prevUboBinding = useUbo ? GL45C.glGetInteger(GL31C.GL_UNIFORM_BUFFER_BINDING) : 0;
      int prevUboSlot0 = useUbo ? GL45C.glGetIntegeri(GL31C.GL_UNIFORM_BUFFER_BINDING, 0) : 0;
      long prevUboSlot0Start = useUbo && prevUboSlot0 != 0 ? GL45C.glGetInteger64i(GL32C.GL_UNIFORM_BUFFER_START, 0) : 0L;
      long prevUboSlot0Size = useUbo && prevUboSlot0 != 0 ? GL45C.glGetInteger64i(GL32C.GL_UNIFORM_BUFFER_SIZE, 0) : 0L;

      try {
         this.performAction(this.vertexData);
         GlStateManager._glBindVertexArray(this.vaoId);
         this.performAction(this.indexData, this.indexBufferId);
         this.shader.bind();
         if (!this.skipUniformSetup) {
            if (!useUbo) {
               ShaderUniform uniform = this.shader.getUniform("ProjMat");
               Matrix4f matrix = this.projectionMatrix != null ? this.projectionMatrix : ProjectionUtils.getProjectionMatrix();
               uniform.performAction(matrix);
               Camera camera = IMinecraft.mc.gameRenderer.mainCamera();
               Matrix4f matrix2 = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
               matrix2.mul(RenderSystem.getModelViewStack());
               this.shader.getUniform("ModelMat").performAction(matrix2);
               this.shader
                  .getUniform("ScreenSize")
                  .performAction((float)IMinecraft.mc.gameRenderer.mainRenderTarget().width, (float)IMinecraft.mc.gameRenderer.mainRenderTarget().height);
            } else {
               UniformBufferObject uniformBufferObject = ShaderFactory.getUniformBufferObject("matrix");
               uniformBufferObject.bindBufferBase();
               if (this.modelViewBuffer == null) {
                  this.modelViewBuffer = MemoryUtil.memAllocFloat(64);
               }

               Camera camera2 = IMinecraft.mc.gameRenderer.mainCamera();
               Matrix4f matrix3 = new Matrix4f().rotation(camera2.rotation().conjugate(new Quaternionf()));
               matrix3.mul(RenderSystem.getModelViewStack());
               matrix3.get(this.modelViewBuffer);
               uniformBufferObject.upload(64L, 64L, MemoryUtil.memAddress0(this.modelViewBuffer));
            }
         }

         this.shader.performAction();
         GlStateManager._glBindBuffer(34962, this.vertexBufferId);
         GlStateManager._glBindBuffer(34963, this.indexBufferId);
         GlStateManager._drawElements(com.mojang.renderpearl.backend.opengl.GlConst.toGl(this.drawMode), n, 5125, 0L);
      } finally {
         if (useUbo) {
            if (prevUboSlot0 != 0) {
               if (prevUboSlot0Size > 0L) {
                  GL45C.glBindBufferRange(GL31C.GL_UNIFORM_BUFFER, 0, prevUboSlot0, prevUboSlot0Start, prevUboSlot0Size);
               } else {
                  GL45C.glBindBufferBase(GL31C.GL_UNIFORM_BUFFER, 0, prevUboSlot0);
               }
            } else {
               GL45C.glBindBufferBase(GL31C.GL_UNIFORM_BUFFER, 0, 0);
            }

            GL45C.glBindBuffer(GL31C.GL_UNIFORM_BUFFER, prevUboBinding);
         }

         GlStateManager._glBindVertexArray(prevVao);
         if (prevVao != 0) {
            GlStateManager._glBindBuffer(34963, prevEbo);
         }

         GlStateManager._glBindBuffer(34962, prevVbo);
         this.shader.unbind();
         if (GL45C.glGetInteger(GL20C.GL_CURRENT_PROGRAM) != prevProgram) {
            GlStateManager._glUseProgram(prevProgram);
         }
      }
   }

   public void performAction(ByteBuffer buffer) {
      GlStateManager._glBindBuffer(34962, this.vertexBufferId);
      GlStateManager._glBufferData(34962, buffer, 35048);
      GlStateManager._glBindBuffer(34962, 0);
   }

   public void performAction(ByteBuffer buffer, int n) {
      GlStateManager._glBindBuffer(34963, this.indexBufferId);
      GlStateManager._glBufferData(34963, buffer, 35048);
      GlStateManager._glBindBuffer(34963, n);
   }

   public static void uploadMatrix(Matrix4f matrix) {
      UniformBufferObject uniformBufferObject = ShaderFactory.getUniformBufferObject("matrix");
      if (modelView == null) {
         modelView = MemoryUtil.memAllocFloat(64);
      }

      if (proj == null) {
         proj = MemoryUtil.memAllocFloat(8);
         timestamp = MemoryUtil.memAddress0(proj);
      }

      matrix.get(modelView);
      MemoryUtil.memPutFloat(timestamp, IMinecraft.mc.gameRenderer.mainRenderTarget().width);
      MemoryUtil.memPutFloat(timestamp + 4L, IMinecraft.mc.gameRenderer.mainRenderTarget().height);
      uniformBufferObject.upload(0L, 64L, MemoryUtil.memAddress0(modelView));
      uniformBufferObject.upload(128L, 8L, timestamp);
   }
}
