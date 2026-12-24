package dev.southside.asm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class AsmUtils implements Opcodes {
   /** Anchors that did not match. A patch that misses its anchor is otherwise silent; tests require this to be empty. */
   public static final List<String> MISSES = java.util.Collections.synchronizedList(new ArrayList<>());

   private AsmUtils() {
   }

   public static MethodNode findMethod(ClassNode cn, String name, String desc) {
      for (MethodNode mn : cn.methods) {
         if (mn.name.equals(name) && (desc == null || mn.desc.equals(desc))) {
            return mn;
         }
      }
      MISSES.add(cn.name + " method " + name + desc);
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

   public static List<MethodInsnNode> findInvokes(MethodNode mn, String owner, String name, String desc) {
      List<MethodInsnNode> out = new ArrayList<>();
      if (mn == null) return out;
      for (AbstractInsnNode insn : mn.instructions) {
         if (matches(insn, owner, name, desc)) {
            out.add((MethodInsnNode) insn);
         }
      }
      if (out.isEmpty()) {
         MISSES.add("in " + mn.name + ": invoke " + owner + "." + name + desc);
      }
      return out;
   }

   private record Site(MethodNode method, MethodInsnNode call, boolean bridged) {
   }

   private static final ThreadLocal<ClassNode> CURRENT = new ThreadLocal<>();

   static void withClass(ClassNode cn, Runnable body) {
      CURRENT.set(cn);
      try {
         body.run();
      } finally {
         CURRENT.remove();
      }
   }

   /**
    * On an already loaded class, calls that other mods wrapped with MixinExtras sit in private bridge methods
    * reached through invokedynamic, so those are searched too, in the order the calls had originally.
    */
   private static List<Site> findSites(MethodNode mn, String owner, String name, String desc) {
      List<Site> out = new ArrayList<>();
      if (mn == null) return out;
      for (AbstractInsnNode insn : mn.instructions) {
         if (matches(insn, owner, name, desc)) {
            out.add(new Site(mn, (MethodInsnNode) insn, false));
         } else if (insn instanceof InvokeDynamicInsnNode indy) {
            MethodNode bridge = bridgeOf(indy);
            if (bridge != null) {
               for (AbstractInsnNode inner : bridge.instructions) {
                  if (matches(inner, owner, name, desc)) {
                     out.add(new Site(bridge, (MethodInsnNode) inner, true));
                  }
               }
            }
         }
      }
      return out;
   }

   private static MethodNode bridgeOf(InvokeDynamicInsnNode indy) {
      ClassNode cn = CURRENT.get();
      if (cn == null) return null;
      for (Object arg : indy.bsmArgs) {
         if (arg instanceof Handle h && h.getOwner().equals(cn.name) && h.getName().startsWith("mixinextras$bridge$")) {
            for (MethodNode m : cn.methods) {
               if (m.name.equals(h.getName()) && m.desc.equals(h.getDesc())) return m;
            }
         }
      }
      return null;
   }

   private static boolean matches(AbstractInsnNode insn, String owner, String name, String desc) {
      return insn instanceof MethodInsnNode min
         && (owner == null || min.owner.equals(owner))
         && (name == null || min.name.equals(name))
         && (desc == null || min.desc.equals(desc));
   }

   private static boolean usesLocals(InsnList insns) {
      for (AbstractInsnNode insn : insns) {
         if (insn instanceof VarInsnNode) return true;
      }
      return false;
   }

   private static int applyAt(MethodNode mn, String owner, String name, String desc, int ordinal, Predicate<Site> action) {
      List<Site> sites = findSites(mn, owner, name, desc);
      int count = 0;
      for (int i = 0; i < sites.size(); i++) {
         if ((ordinal < 0 || i == ordinal) && action.test(sites.get(i))) {
            count++;
         }
      }
      if (count == 0 && mn != null) {
         MISSES.add("in " + mn.name + ": " + (sites.isEmpty() ? "invoke " : "ordinal " + ordinal + " of ") + owner + "." + name + desc);
      }
      return count;
   }

   public static void requireDeclaredField(org.objectweb.asm.tree.ClassNode cn, String field, String desc) {
      if (cn.fields.stream().noneMatch(f -> f.name.equals(field) && f.desc.equals(desc))) {
         MISSES.add("field " + cn.name + "." + field + " " + desc);
      }
   }

   public static void requireField(MethodNode mn, int opcode, String field) {
      for (AbstractInsnNode insn : mn.instructions) {
         if (insn.getOpcode() == opcode && insn instanceof org.objectweb.asm.tree.FieldInsnNode fin && fin.name.equals(field)) {
            return;
         }
      }
      MISSES.add("in " + mn.name + ": field " + field);
   }

   public static int injectBeforeInvoke(MethodNode mn, String owner, String name, String desc, int ordinal, java.util.function.Supplier<InsnList> factory) {
      return applyAt(mn, owner, name, desc, ordinal, site -> {
         InsnList insns = factory.get();
         if (site.bridged() && usesLocals(insns)) return false;
         site.method().instructions.insertBefore(site.call(), insns);
         return true;
      });
   }

   public static int injectAfterInvoke(MethodNode mn, String owner, String name, String desc, int ordinal, java.util.function.Supplier<InsnList> factory) {
      return applyAt(mn, owner, name, desc, ordinal, site -> {
         InsnList insns = factory.get();
         if (site.bridged() && usesLocals(insns)) return false;
         site.method().instructions.insert(site.call(), insns);
         return true;
      });
   }

   public static int redirectInvoke(MethodNode mn, String owner, String name, String desc, int ordinal,
                                    String hookOwner, String hookName, String hookDesc) {
      return applyAt(mn, owner, name, desc, ordinal, site -> {
         retarget(site.call(), hookOwner, hookName, hookDesc);
         return true;
      });
   }

   /**
    * Points an existing call at a static hook. The node is rewritten rather than replaced: other mods'
    * MixinExtras injectors run after us and hold on to the node they are going to wrap.
    */
   public static void retarget(MethodInsnNode call, String hookOwner, String hookName, String hookDesc) {
      call.setOpcode(INVOKESTATIC);
      call.owner = hookOwner;
      call.name = hookName;
      call.desc = hookDesc;
      call.itf = false;
   }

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
