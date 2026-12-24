package dev.southside.asm;

public final class PatchRegistry {
   private PatchRegistry() {
   }

   public static void registerAll(PatchEngine engine) {
      engine.clear();
      CorePatches.register(engine);
      NetworkPatches.register(engine);
      EntityPatches.register(engine);
      GuiPatches.register(engine);
      RenderPatches.register(engine);
   }
}
