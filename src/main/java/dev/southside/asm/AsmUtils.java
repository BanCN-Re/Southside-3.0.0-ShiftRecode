package dev.southside.asm;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Pure method-body ASM 9 transformation utilities.
 * Never adds/removes fields, methods, or interfaces (100% HotSpot RetransformClasses safe).
 */
public final class AsmUtils implements Opcodes {
   private AsmUtils() {
   }

   public static MethodNode findMethod(ClassNode cn, String name, String desc) {
      for (MethodNode mn : cn.methods) {
         if (mn.name.equals(name) && (desc == null || mn.desc.equals(desc))) {
            return mn;
         }
      }
      return null;
   }

   public static List<MethodNode> findMethodsByName(ClassNode cn, String name) {
      List<MethodNode> out = new ArrayList<>();
      for (MethodNode mn : cn.methods) {
         if (mn.name.equals(name)) {
            out.add(mn);
         }
      }
      return out;
   }

   public static boolean isReturnOpcode(int op) {
      return op >= IRETURN && op <= RETURN;
   }

   public static void injectHead(MethodNode mn, InsnList insns) {
      if (mn == null || insns == null || insns.size() == 0) return;
      mn.instructions.insert(insns);
   }

   /**
    * Inserts a cloned InsnList before every normal return instruction (RETURN/ARETURN/IRETURN/...).
    */
   public static int injectBeforeReturns(MethodNode mn, java.util.function.Supplier<InsnList> factory) {
      if (mn == null) return 0;
      List<AbstractInsnNode> targets = new ArrayList<>();
      for (AbstractInsnNode insn : mn.instructions) {
         if (isReturnOpcode(insn.getOpcode())) {
            targets.add(insn);
         }
      }
      for (AbstractInsnNode ret : targets) {
         mn.instructions.insertBefore(ret, factory.get());
      }
      return targets.size();
   }

   /**
    * Finds all MethodInsnNodes matching (owner, name, desc). Null fields act as wildcards.
    */
   public static List<MethodInsnNode> findInvokes(MethodNode mn, String owner, String name, String desc) {
      List<MethodInsnNode> out = new ArrayList<>();
      if (mn == null) return out;
      for (AbstractInsnNode insn : mn.instructions) {
         if (insn instanceof MethodInsnNode min) {
            if ((owner == null || min.owner.equals(owner))
               && (name == null || min.name.equals(name))
               && (desc == null || min.desc.equals(desc))) {
               out.add(min);
            }
         }
      }
      return out;
   }

   public static int injectBeforeInvoke(MethodNode mn, String owner, String name, String desc, int ordinal, java.util.function.Supplier<InsnList> factory) {
      List<MethodInsnNode> matches = findInvokes(mn, owner, name, desc);
      int count = 0;
      for (int i = 0; i < matches.size(); i++) {
         if (ordinal < 0 || i == ordinal) {
            mn.instructions.insertBefore(matches.get(i), factory.get());
            count++;
         }
      }
      return count;
   }

   public static int injectAfterInvoke(MethodNode mn, String owner, String name, String desc, int ordinal, java.util.function.Supplier<InsnList> factory) {
      List<MethodInsnNode> matches = findInvokes(mn, owner, name, desc);
      int count = 0;
      for (int i = 0; i < matches.size(); i++) {
         if (ordinal < 0 || i == ordinal) {
            mn.instructions.insert(matches.get(i), factory.get());
            count++;
         }
      }
      return count;
   }

   public static int redirectInvoke(MethodNode mn, String owner, String name, String desc, int ordinal,
                                    String hookOwner, String hookName, String hookDesc) {
      List<MethodInsnNode> matches = findInvokes(mn, owner, name, desc);
      int count = 0;
      for (int i = 0; i < matches.size(); i++) {
         if (ordinal < 0 || i == ordinal) {
            MethodInsnNode target = matches.get(i);
            MethodInsnNode replacement = new MethodInsnNode(INVOKESTATIC, hookOwner, hookName, hookDesc, false);
            mn.instructions.set(target, replacement);
            count++;
         }
      }
      return count;
   }

   /**
    * Replaces the entire body of a method with a single static delegation call.
    * For instance methods, passes `this` as arg 0 followed by all original parameters.
    */
   public static void delegateWholeMethod(MethodNode mn, String hookOwner, String hookName) {
      boolean isStatic = (mn.access & ACC_STATIC) != 0;
      Type[] argTypes = Type.getArgumentTypes(mn.desc);
      Type retType = Type.getReturnType(mn.desc);

      StringBuilder hookDesc = new StringBuilder("(");
      if (!isStatic) {
         hookDesc.append("Ljava/lang/Object;");
      }
      for (Type t : argTypes) {
         hookDesc.append(t.getDescriptor());
      }
      hookDesc.append(")").append(retType.getDescriptor());

      delegateWholeMethod(mn, hookOwner, hookName, hookDesc.toString());
   }

   public static void delegateWholeMethod(MethodNode mn, String hookOwner, String hookName, String hookDesc) {
      boolean isStatic = (mn.access & ACC_STATIC) != 0;
      Type[] argTypes = Type.getArgumentTypes(mn.desc);
      Type retType = Type.getReturnType(mn.desc);

      InsnList list = new InsnList();
      int slot = 0;
      if (!isStatic) {
         list.add(new VarInsnNode(ALOAD, 0));
         slot = 1;
      }
      for (Type t : argTypes) {
         list.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
         slot += t.getSize();
      }
      list.add(new MethodInsnNode(INVOKESTATIC, hookOwner, hookName, hookDesc, false));
      list.add(new InsnNode(retType.getOpcode(IRETURN)));

      mn.instructions.clear();
      mn.tryCatchBlocks.clear();
      if (mn.localVariables != null) {
         mn.localVariables.clear();
      }
      mn.instructions.add(list);
   }

   /**
    * Helper to build a cancellable HEAD check for void methods:
    * if (hookOwner.hookName(args...)) return;
    */
   public static InsnList cancellableVoidHead(MethodNode mn, String hookOwner, String hookName, String hookDesc) {
      boolean isStatic = (mn.access & ACC_STATIC) != 0;
      Type[] argTypes = Type.getArgumentTypes(mn.desc);
      InsnList list = new InsnList();
      int slot = 0;
      if (!isStatic) {
         list.add(new VarInsnNode(ALOAD, 0));
         slot = 1;
      }
      for (Type t : argTypes) {
         list.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
         slot += t.getSize();
      }
      LabelNode cont = new LabelNode();
      list.add(new MethodInsnNode(INVOKESTATIC, hookOwner, hookName, hookDesc, false));
      list.add(new JumpInsnNode(IFEQ, cont));
      list.add(new InsnNode(RETURN));
      list.add(cont);
      return list;
   }

   /**
    * ClassWriter with COMPUTE_FRAMES that resolves common superclasses purely from
    * bytecode classfile headers (getResourceAsStream + ClassReader) WITHOUT ever calling
    * Class.forName(). Calling Class.forName() inside a ClassFileTransformer causes
    * LinkageError: attempted duplicate class definition when transforming a class
    * currently being loaded.
    */
   public static final class SafeClassWriter extends ClassWriter {
      private record TypeMeta(boolean isInterface, String superName, String[] interfaces) {}

      private static final java.util.Map<String, TypeMeta> META_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
      private final ClassLoader loader;
      private final String currentClassName;
      private final TypeMeta currentClassMeta;

      public SafeClassWriter(ClassLoader loader) {
         this(loader, null, null, null, false);
      }

      public SafeClassWriter(ClassLoader loader, ClassNode cn) {
         this(
            loader,
            cn != null ? cn.name : null,
            cn != null ? cn.superName : null,
            cn != null && cn.interfaces != null ? cn.interfaces.toArray(new String[0]) : null,
            cn != null && (cn.access & ACC_INTERFACE) != 0
         );
      }

      private SafeClassWriter(ClassLoader loader, String curName, String curSuper, String[] curIfaces, boolean curIface) {
         super(COMPUTE_FRAMES | COMPUTE_MAXS);
         this.loader = loader != null ? loader : ClassLoader.getSystemClassLoader();
         this.currentClassName = curName;
         this.currentClassMeta = curName != null ? new TypeMeta(curIface, curSuper, curIfaces != null ? curIfaces : new String[0]) : null;
      }

      @Override
      protected ClassLoader getClassLoader() {
         return this.loader;
      }

      private TypeMeta loadMeta(String internalName) {
         if (internalName == null) return null;
         if (internalName.equals(this.currentClassName) && this.currentClassMeta != null) {
            return this.currentClassMeta;
         }
         TypeMeta cached = META_CACHE.get(internalName);
         if (cached != null) return cached;

         String res = internalName + ".class";
         java.io.InputStream is = this.loader.getResourceAsStream(res);
         if (is == null) {
            is = ClassLoader.getSystemResourceAsStream(res);
         }
         if (is == null) {
            return null;
         }
         try (java.io.InputStream in = is) {
            org.objectweb.asm.ClassReader cr = new org.objectweb.asm.ClassReader(in.readAllBytes());
            TypeMeta meta = new TypeMeta(
               (cr.getAccess() & ACC_INTERFACE) != 0,
               cr.getSuperName(),
               cr.getInterfaces()
            );
            META_CACHE.put(internalName, meta);
            return meta;
         } catch (Throwable ignored) {
            return null;
         }
      }

      private boolean isAssignableFrom(String target, String candidate) {
         if (target.equals(candidate)) return true;
         if ("java/lang/Object".equals(target)) return true;
         java.util.ArrayDeque<String> queue = new java.util.ArrayDeque<>();
         java.util.HashSet<String> visited = new java.util.HashSet<>();
         queue.add(candidate);
         while (!queue.isEmpty()) {
            String cur = queue.poll();
            if (cur == null || !visited.add(cur)) continue;
            if (target.equals(cur)) return true;
            TypeMeta m = loadMeta(cur);
            if (m == null) continue;
            if (m.superName != null) queue.add(m.superName);
            for (String iface : m.interfaces) {
               if (iface != null) queue.add(iface);
            }
         }
         return false;
      }

      @Override
      protected String getCommonSuperClass(String type1, String type2) {
         if (type1.equals(type2)) return type1;
         if ("java/lang/Object".equals(type1) || "java/lang/Object".equals(type2)) {
            return "java/lang/Object";
         }
         if (isAssignableFrom(type1, type2)) return type1;
         if (isAssignableFrom(type2, type1)) return type2;

         TypeMeta m1 = loadMeta(type1);
         TypeMeta m2 = loadMeta(type2);
         if (m1 == null || m2 == null || m1.isInterface || m2.isInterface) {
            return "java/lang/Object";
         }
         java.util.HashSet<String> ancestors = new java.util.HashSet<>();
         String cur = type1;
         while (cur != null) {
            ancestors.add(cur);
            TypeMeta m = loadMeta(cur);
            cur = m != null ? m.superName : null;
         }
         cur = type2;
         while (cur != null) {
            if (ancestors.contains(cur)) {
               return cur;
            }
            TypeMeta m = loadMeta(cur);
            cur = m != null ? m.superName : null;
         }
         return "java/lang/Object";
      }
   }
}
