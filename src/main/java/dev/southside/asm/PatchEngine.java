package dev.southside.asm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * Pure method-body ASM 9 bytecode patch engine (zero Sponge Mixin, zero AccessTransformer).
 * Shared identically by:
 *   1. NeoForge ClassProcessorProvider (mods/Southside.jar)
 *   2. Java Agent ClassFileTransformer (-javaagent & JDK Attach hot-loading)
 */
public final class PatchEngine {
   private static final PatchEngine INSTANCE = new PatchEngine();

   @FunctionalInterface
   public interface ClassPatcher {
      /**
       * Modifies method bodies in-place on the given ClassNode.
       * Must NOT add/remove fields, methods, or interfaces.
       * @return true if bytecode was modified.
       */
      boolean patch(ClassNode cn);
   }

   private final Map<String, List<ClassPatcher>> patchers = new LinkedHashMap<>();

   private PatchEngine() {
   }

   public static PatchEngine getInstance() {
      return INSTANCE;
   }

   public synchronized void clear() {
      this.patchers.clear();
   }

   public synchronized void register(String internalName, ClassPatcher patcher) {
      this.patchers.computeIfAbsent(internalName, k -> new ArrayList<>()).add(patcher);
   }

   public synchronized boolean hasTarget(String internalName) {
      List<ClassPatcher> list = this.patchers.get(internalName);
      return list != null && !list.isEmpty();
   }

   public synchronized Set<String> targetInternalNames() {
      return new LinkedHashSet<>(this.patchers.keySet());
   }

   public boolean patchClassNode(String internalName, ClassNode cn) {
      if (internalName == null || cn == null) return false;
      List<ClassPatcher> list;
      synchronized (this) {
         list = this.patchers.get(internalName);
         if (list == null || list.isEmpty()) return false;
         list = new ArrayList<>(list);
      }
      boolean modified = false;
      for (ClassPatcher patcher : list) {
         try {
            if (patcher.patch(cn)) {
               modified = true;
            }
         } catch (Throwable t) {
            System.err.println("[Southside-PatchEngine] Patcher failed on " + internalName + ": " + t);
            t.printStackTrace(System.err);
         }
      }
      return modified;
   }

   public byte[] transformBytes(ClassLoader resolveLoader, String internalName, byte[] classfileBuffer) {
      if (internalName == null || classfileBuffer == null || !hasTarget(internalName)) {
         return null;
      }
      try {
         ClassReader cr = new ClassReader(classfileBuffer);
         ClassNode cn = new ClassNode();
         cr.accept(cn, ClassReader.EXPAND_FRAMES);
         if (!patchClassNode(internalName, cn)) {
            return null;
         }
         AsmUtils.SafeClassWriter cw = new AsmUtils.SafeClassWriter(resolveLoader, cn);
         cn.accept(cw);
         return cw.toByteArray();
      } catch (Throwable t) {
         System.err.println("[Southside-PatchEngine] Failed transforming " + internalName + ": " + t);
         t.printStackTrace(System.err);
         return null;
      }
   }
}
