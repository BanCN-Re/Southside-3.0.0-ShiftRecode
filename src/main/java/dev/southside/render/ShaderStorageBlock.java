package dev.southside.render;

import org.lwjgl.opengl.GL45C;

public class ShaderStorageBlock {
   public final ShaderProgram program;
   public final int blockIndex;

   public ShaderStorageBlock(ShaderProgram program2, int n) {
      this.program = program2;
      this.blockIndex = n;
   }

   public ShaderProgram getProgram() {
      return this.program;
   }

   public int getBlockIndex() {
      return this.blockIndex;
   }

   public void shaderStorageBlockBinding(int n) {
      GL45C.glShaderStorageBlockBinding(this.program.getProgramId(), this.blockIndex, n);
   }
}
