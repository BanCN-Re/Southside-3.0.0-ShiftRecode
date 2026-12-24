package dev.southside;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.southside.asm.AsmUtils;
import dev.southside.asm.PatchEngine;
import dev.southside.asm.PatchRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

/**
 * The patches and the reflection helpers name game members as strings, so a game update breaks them
 * without any compile error. These tests check every such name against the classes on the classpath.
 */
class PortSmokeTest {
   private static final ClassLoader LOADER = PortSmokeTest.class.getClassLoader();

   @Test
   void mixinListsEveryPatchedClass() throws IOException {
      PatchRegistry.registerAll(PatchEngine.getInstance());
      ClassNode mixin = read("dev/southside/fabric/mixin/PatchTargets", ClassReader.SKIP_CODE);
      Set<String> listed = new TreeSet<>();
      for (AnnotationNode annotation : mixin.invisibleAnnotations) {
         List<?> targets = (List<?>)annotation.values.get(annotation.values.indexOf("targets") + 1);
         targets.forEach(target -> listed.add(((String)target).replace('.', '/')));
      }

      assertEquals(new TreeSet<>(PatchEngine.getInstance().targetInternalNames()), listed);
   }

   @Test
   void everyPatchAppliesAndVerifies() throws IOException {
      PatchEngine engine = PatchEngine.getInstance();
      PatchRegistry.registerAll(engine);
      List<String> problems = new ArrayList<>();

      for (String target : engine.targetInternalNames()) {
         ClassNode node = read(target, ClassReader.EXPAND_FRAMES);
         // Hot attach retransforms loaded classes, and the JVM rejects any change to their shape
         List<String> shape = shape(node);
         AsmUtils.MISSES.clear();
         if (!engine.patchClassNode(target, node)) {
            problems.add(target + ": unchanged");
         }

         AsmUtils.MISSES.forEach(miss -> problems.add(target + ": missed " + miss));
         if (!shape.equals(shape(node))) {
            problems.add(target + ": patch adds or removes members or interfaces");
         }

         AsmUtils.SafeClassWriter writer = new AsmUtils.SafeClassWriter(LOADER, node);
         node.accept(writer);
         ClassNode patched = new ClassNode();
         new ClassReader(writer.toByteArray()).accept(patched, ClassReader.EXPAND_FRAMES);
         verify(patched, problems);
      }

      assertEquals("", String.join("\n", problems));
   }

   @Test
   void reflectionNamesExist() throws IOException {
      // McAccess.getXxx(Owner.class, instance, "name") and the invoke forms
      Pattern call = Pattern.compile(
         "McAccess\\.(get|set|getStatic|setStatic|invoke|invoke0|invokeStatic)(?:Object|Int|Long|Float|Double|Boolean)?\\("
            + "\\s*([A-Za-z_][\\w.]*)\\.class\\s*,\\s*(?:[^,\"()]*(?:\\([^()]*\\))?[^,\"()]*,\\s*)??\"(\\w+)\""
      );
      List<String> problems = new ArrayList<>();
      List<Path> sources;
      try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
         sources = files.filter(file -> file.toString().endsWith(".java")).toList();
      }

      for (Path file : sources) {
         String source = Files.readString(file);
         Matcher matcher = call.matcher(source);
         while (matcher.find()) {
            String simple = matcher.group(2);
            String outer = simple.split("\\.")[0];
            Matcher imported = Pattern.compile("(?m)^import ([\\w.]+\\." + outer + ");").matcher(source);
            if (!imported.find()) {
               continue;
            }

            String owner = (imported.group(1) + simple.substring(outer.length())).replace('.', '/');
            if (!owner.startsWith("net/minecraft/") && !owner.startsWith("com/mojang/")) {
               continue;
            }

            if (simple.contains(".")) {
               owner = owner.substring(0, owner.lastIndexOf('/')) + "$" + owner.substring(owner.lastIndexOf('/') + 1);
            }

            boolean method = matcher.group(1).startsWith("invoke");
            if (!declares(owner, matcher.group(3), method)) {
               problems.add(file.getFileName() + ": " + owner + "." + matcher.group(3));
            }
         }
      }

      assertEquals("", String.join("\n", problems));
   }

   private static List<String> shape(ClassNode node) {
      List<String> shape = new ArrayList<>(List.of(node.access + " " + node.superName + " " + node.interfaces));
      node.fields.forEach(field -> shape.add(field.access + " " + field.name + field.desc));
      node.methods.forEach(method -> shape.add(method.access + " " + method.name + method.desc));
      return shape;
   }

   private static void verify(ClassNode node, List<String> problems) throws IOException {
      for (MethodNode method : node.methods) {
         for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && call.owner.startsWith("dev/southside/")) {
               MethodNode hook = resolve(call.owner, call.name, call.desc);
               boolean isStatic = call.getOpcode() == Opcodes.INVOKESTATIC;
               if (hook == null || ((hook.access & Opcodes.ACC_STATIC) != 0) != isStatic || (hook.access & Opcodes.ACC_PUBLIC) == 0) {
                  problems.add(node.name + "." + method.name + ": no usable hook " + call.owner + "." + call.name + call.desc);
               }
            }
         }

         SimpleVerifier verifier = new SimpleVerifier(
            Opcodes.ASM9,
            Type.getObjectType(node.name),
            node.superName == null ? null : Type.getObjectType(node.superName),
            node.interfaces.stream().map(Type::getObjectType).toList(),
            (node.access & Opcodes.ACC_INTERFACE) != 0
         ) {
         };
         verifier.setClassLoader(LOADER);
         try {
            new Analyzer<>(verifier).analyze(node.name, method);
         } catch (Exception e) {
            problems.add(node.name + "." + method.name + method.desc + ": " + e.getMessage());
         }
      }
   }

   private static MethodNode resolve(String owner, String name, String desc) throws IOException {
      ClassNode node = read(owner, ClassReader.SKIP_CODE);
      for (MethodNode method : node.methods) {
         if (method.name.equals(name) && method.desc.equals(desc)) {
            return method;
         }
      }

      return null;
   }

   private static boolean declares(String owner, String name, boolean method) throws IOException {
      for (String type = owner; type != null; ) {
         ClassNode node = read(type, ClassReader.SKIP_CODE);
         boolean found = method
            ? node.methods.stream().anyMatch(member -> member.name.equals(name))
            : node.fields.stream().anyMatch(member -> member.name.equals(name));
         if (found) {
            return true;
         }

         type = node.superName;
      }

      return false;
   }

   private static ClassNode read(String name, int flags) throws IOException {
      try (InputStream in = LOADER.getResourceAsStream(name + ".class")) {
         if (in == null) {
            throw new IOException("Class not on the classpath: " + name);
         }

         ClassNode node = new ClassNode();
         new ClassReader(in.readAllBytes()).accept(node, flags);
         return node;
      }
   }
}
