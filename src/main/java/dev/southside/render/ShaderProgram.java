package dev.southside.render;

import com.mojang.blaze3d.opengl.GlStateManager;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Map;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL45C;

public class ShaderProgram {
   public static int count;
   public int previousProgramId;
   public int programId;
   public final Map<Integer, ShaderStorageBlock> shaderStorageBlocks = new Object2ObjectOpenHashMap();
   public final Map<String, UniformBlock> uniformBlocks = new Object2ObjectOpenHashMap();
   public final Map<String, ShaderUniform> uniforms = new Object2ObjectOpenHashMap();

   public ShaderProgram(int n) {
      this.programId = n;
      GL45C.glBindFragDataLocation(n, 0, "fragColor");
   }

   public int getProgramId() {
      return this.programId;
   }

   public void bind() {
      int current = GL45C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
      count = current;
      if (current != this.programId) {
         this.previousProgramId = current;
         GlStateManager._glUseProgram(this.programId);
         count = this.programId;
      }
   }

   public void unbind() {
      if (this.programId != 0
         && GL45C.glGetInteger(GL20C.GL_CURRENT_PROGRAM) == this.programId
         && this.previousProgramId != this.programId) {
         GlStateManager._glUseProgram(this.previousProgramId);
         count = this.previousProgramId;
      }
   }

   public ShaderUniform getUniform(String text) {
      return this.uniforms.computeIfAbsent(text, text2 -> new ShaderUniform(this, text2));
   }

   public void applyText(String text) {
      UniformBlock uniformBlock = this.uniformBlocks.computeIfAbsent(text, text2 -> new UniformBlock(this, text2));
      uniformBlock.uniformBlockBinding();
   }

   public void performAction(int n, int n2) {
      ShaderStorageBlock shaderStorageBlock = this.shaderStorageBlocks.computeIfAbsent(n, integer -> new ShaderStorageBlock(this, integer));
      shaderStorageBlock.shaderStorageBlockBinding(n2);
   }

   public void performAction() {
      for (ShaderUniform uniform : this.uniforms.values()) {
         uniform.performAction();
      }
   }

   public boolean isValid() {
      return !this.uniformBlocks.isEmpty();
   }

   public void performActionEx() {
      GL45C.glDeleteProgram(this.programId);
      this.programId = 0;
   }
}
