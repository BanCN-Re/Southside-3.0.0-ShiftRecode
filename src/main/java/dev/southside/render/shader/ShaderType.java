package dev.southside.render.shader;

public enum ShaderType {
   VERTEX("Vertex", 35633),
   FRAGMENT("Fragment", 35632);

   public final String displayName;
   public final int glShaderType;

   ShaderType(String text, int n) {
      this.displayName = text;
      this.glShaderType = n;
   }

   // $VF: synthetic method
   private static ShaderType[] getShaderTypeArray() {
      return new ShaderType[]{VERTEX, FRAGMENT};
   }


}
