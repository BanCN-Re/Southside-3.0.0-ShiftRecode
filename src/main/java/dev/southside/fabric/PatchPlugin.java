package dev.southside.fabric;

import dev.southside.asm.AsmUtils;
import dev.southside.asm.PatchEngine;
import dev.southside.asm.PatchRegistry;
import dev.southside.patch.PatchAgent;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Fabric's way into the ASM patch engine. The only mixin is an empty one naming every patched class;
 * once it has been applied, the class node is handed to the registered patchers.
 */
public final class PatchPlugin implements IMixinConfigPlugin {
   private static final Logger LOGGER = LoggerFactory.getLogger("Southside-Patches");

   @Override
   public void onLoad(String mixinPackage) {
      if ("agent".equals(System.getProperty(PatchAgent.MODE_PROPERTY))) {
         LOGGER.warn("Southside is already patching as a Java agent; the mod in mods/ leaves the classes alone");
         return;
      }
      // Tells a later hot attach to stay out
      System.setProperty(PatchAgent.MODE_PROPERTY, "fabric");
      PatchRegistry.registerAll(PatchEngine.getInstance());
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
      // Classes are transformed on several threads, and the miss list is shared
      synchronized (AsmUtils.MISSES) {
         AsmUtils.MISSES.clear();
         PatchEngine.getInstance().patchClassNode(targetClass.name, targetClass);
         AsmUtils.MISSES.forEach(miss -> LOGGER.error("Patch point not found in {}: {}", targetClassName, miss));
      }
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      return true;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
