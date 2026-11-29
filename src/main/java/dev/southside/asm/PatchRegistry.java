package dev.southside.asm;


/**
 * Registers all pure method-body ASM 9 patchers replacing all 102 Sponge Mixins.
 * Zero net.minecraft.* class references in this package so it is safe to register
 * during premain before Minecraft's classloader exists.
 */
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
