package dev.southside.asm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

public final class PatchEngine {
   private static final PatchEngine INSTANCE = new PatchEngine();

   @FunctionalInterface
   public interface ClassPatcher {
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
      boolean[] modified = new boolean[1];
      for (ClassPatcher patcher : list) {
         try {
            AsmUtils.withClass(cn, () -> modified[0] |= patcher.patch(cn));
         } catch (Throwable t) {
            System.err.println("[Southside-PatchEngine] Patcher failed on " + internalName + ": " + t);
            t.printStackTrace(System.err);
         }
      }
      return modified[0];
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
