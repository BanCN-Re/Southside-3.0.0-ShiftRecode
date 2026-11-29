package dev.southside.asm;

import java.util.Set;
import net.neoforged.neoforgespi.transformation.ClassProcessor;
import net.neoforged.neoforgespi.transformation.ProcessorName;

/**
 * NeoForge 1.21.11 ClassProcessor executing Southside's 0-Mixin ASM 9 patches
 * directly when Southside.jar is placed in the mods/ folder.
 */
public final class SouthsideClassProcessor implements ClassProcessor {
   private static final ProcessorName NAME = new ProcessorName("southside", "patches");
   private final PatchEngine engine = PatchEngine.getInstance();
   private final Set<String> targets;

   public SouthsideClassProcessor() {
      PatchRegistry.registerAll(this.engine);
      this.targets = this.engine.targetInternalNames();
      if (!"agent".equals(System.getProperty("southside.patcher.mode"))) {
         System.setProperty("southside.patcher.mode", "neoforge");
      }
      System.out.println("[Southside-ClassProcessor] Registered " + this.targets.size() + " 0-Mixin ASM target classes");
   }

   @Override
   public ProcessorName name() {
      return NAME;
   }

   @Override
   public boolean handlesClass(SelectionContext context) {
      if (context == null || context.empty() || context.type() == null) {
         return false;
      }
      if ("agent".equals(System.getProperty("southside.patcher.mode"))) {
         return false;
      }
      return this.targets.contains(context.type().getInternalName());
   }

   @Override
   public ComputeFlags processClass(TransformationContext context) {
      if ("agent".equals(System.getProperty("southside.patcher.mode"))) {
         return ComputeFlags.NO_REWRITE;
      }
      String internal = context.type().getInternalName();
      boolean modified = this.engine.patchClassNode(internal, context.node());
      if (modified) {
         context.audit("southside_asm_patch");
         return ComputeFlags.COMPUTE_FRAMES;
      }
      return ComputeFlags.NO_REWRITE;
   }
}
