package dev.southside.patch;

import dev.southside.asm.PatchEngine;
import dev.southside.asm.PatchRegistry;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Dual-mode Java Agent entry point (0-Mixin, 0-AccessTransformer):
 *  - premain:   -javaagent:Southside-Launcher.jar (transforms classes at load time)
 *  - agentmain: invoked via JDK Attach API (com.sun.tools.attach.VirtualMachine.loadAgent)
 *               to hot-attach into an already-running Minecraft 1.21.11 NeoForge client.
 */
public final class PatchAgent {
   private static volatile Instrumentation instrumentation;
   private static volatile Path agentJarPath;
   private static volatile PayloadClassLoader payloadLoader;
   private static volatile boolean premainMode = false;
   private static final AtomicBoolean transformerInstalled = new AtomicBoolean(false);
   private static final AtomicBoolean agentMainRan = new AtomicBoolean(false);
   private static final Set<Module> bridgedModules = ConcurrentHashMap.newKeySet();
   private static final Object BRIDGE_LOCK = new Object();

   private PatchAgent() {
   }

   public static Instrumentation getInstrumentation() {
      return instrumentation;
   }

   public static Path getAgentJarPath() {
      return agentJarPath;
   }

   public static PayloadClassLoader getPayloadLoader() {
      return payloadLoader;
   }

   public static boolean isPremainMode() {
      return premainMode;
   }

   private static Path resolveJarPath(String args) {
      if (args != null && !args.isBlank()) {
         Path p = Path.of(args.trim());
         if (Files.isRegularFile(p)) {
            return p.toAbsolutePath();
         }
      }
      try {
         Path p = Path.of(PatchAgent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
         if (Files.isRegularFile(p)) {
            return p.toAbsolutePath();
         }
      } catch (Throwable ignored) {
      }
      return null;
   }

   public static void premain(String args, Instrumentation inst) {
      instrumentation = inst;
      premainMode = true;
      System.setProperty("southside.patcher.mode", "agent");
      agentJarPath = resolveJarPath(args);
      openJdkModules(inst, PatchAgent.class.getModule());
      System.out.println("[Southside-Agent] premain active, jar=" + agentJarPath);
      installTransformerOnce(inst);
   }

   public static void agentmain(String args, Instrumentation inst) {
      if ("neoforge".equals(System.getProperty("southside.patcher.mode"))) {
         System.out.println("[Southside-Agent] Southside is already loaded via mods/ (NeoForge ClassProcessor); skipping duplicate attach.");
         return;
      }
      if (premainMode || !agentMainRan.compareAndSet(false, true)) {
         System.out.println("[Southside-Agent] Southside agent is already attached to this JVM; ignoring duplicate attach.");
         return;
      }
      instrumentation = inst;
      System.setProperty("southside.patcher.mode", "agent");
      if (agentJarPath == null) {
         agentJarPath = resolveJarPath(args);
      }
      openJdkModules(inst, PatchAgent.class.getModule());
      System.out.println("[Southside-Agent] agentmain attach active, jar=" + agentJarPath);

      try {
         Class<?> mcClass = findLoadedClass(inst, "net.minecraft.client.Minecraft");
         if (mcClass == null) {
            System.err.println("[Southside-Agent] net.minecraft.client.Minecraft is not loaded yet; installing load-time transformer");
            installTransformerOnce(inst);
            return;
         }

         ClassLoader gameLoader = mcClass.getClassLoader();
         System.out.println("[Southside-Agent] Found Minecraft on classloader: " + gameLoader);

         PayloadClassLoader pcl = ensurePayloadBridgeInstalled(gameLoader);
         if (pcl == null) {
            throw new IllegalStateException("Failed to install PayloadClassLoader onto " + gameLoader);
         }

         ensureModuleReads(mcClass.getModule(), pcl.getUnnamedModule());
         installTransformerOnce(inst);
         retransformLoadedTargets(inst);

         Class<?> bootstrap = Class.forName("dev.southside.patch.DllBootstrap", true, pcl);
         Method start = bootstrap.getMethod("start", String.class);
         start.invoke(null, agentJarPath != null ? agentJarPath.toString() : "");
      } catch (Throwable t) {
         System.err.println("[Southside-Agent] agentmain failed: " + t);
         t.printStackTrace(System.err);
      }
   }

   private static Class<?> findLoadedClass(Instrumentation inst, String binaryName) {
      for (Class<?> cls : inst.getAllLoadedClasses()) {
         if (cls != null && binaryName.equals(cls.getName())) {
            return cls;
         }
      }
      return null;
   }

   public static PayloadClassLoader ensurePayloadBridgeInstalled(ClassLoader gameLoader) {
      if (gameLoader == null) return null;
      if (findFallbackField(gameLoader.getClass()) == null) {
         return payloadLoader;
      }
      PayloadClassLoader existing = payloadLoader;
      if (existing != null && existing.getGameLoader() == gameLoader) {
         recheckFallbackIfNeeded(gameLoader, existing);
         return existing;
      }
      synchronized (BRIDGE_LOCK) {
         if (payloadLoader != null && payloadLoader.getGameLoader() == gameLoader) {
            recheckFallbackIfNeeded(gameLoader, payloadLoader);
            return payloadLoader;
         }
         Path jar = agentJarPath;
         if (jar == null || !Files.isRegularFile(jar)) {
            System.err.println("[Southside-Agent] Cannot create PayloadClassLoader: agentJarPath=" + jar);
            return null;
         }
         try {
            ClassLoader origFallback = readFallbackClassLoader(gameLoader);
            PayloadClassLoader pcl = new PayloadClassLoader(jar, gameLoader, origFallback);
            openJdkModules(instrumentation, pcl.getUnnamedModule());
            openJdkModules(instrumentation, gameLoader.getUnnamedModule());
            writeFallbackClassLoader(gameLoader, pcl);
            payloadLoader = pcl;
            System.out.println("[Southside-Agent] Bridged PayloadClassLoader ("
               + pcl.getClassCount() + " classes, " + pcl.getResourceCount() + " resources) into " + gameLoader);
            return pcl;
         } catch (Throwable t) {
            System.err.println("[Southside-Agent] Failed wiring PayloadClassLoader into " + gameLoader + ": " + t);
            t.printStackTrace(System.err);
            return null;
         }
      }
   }

   private static void recheckFallbackIfNeeded(ClassLoader gameLoader, PayloadClassLoader pcl) {
      try {
         ClassLoader cur = readFallbackClassLoader(gameLoader);
         if (cur != null && cur != pcl) {
            writeFallbackClassLoader(gameLoader, pcl);
         }
      } catch (Throwable ignored) {
      }
   }

   private static Field findFallbackField(Class<?> cls) {
      Class<?> cur = cls;
      while (cur != null) {
         try {
            return cur.getDeclaredField("fallbackClassLoader");
         } catch (NoSuchFieldException ignored) {
            cur = cur.getSuperclass();
         }
      }
      return null;
   }

   private static ClassLoader readFallbackClassLoader(ClassLoader gameLoader) {
      try {
         Field f = findFallbackField(gameLoader.getClass());
         if (f == null) return ClassLoader.getSystemClassLoader();
         openPackageToAgent(f.getDeclaringClass().getModule(), f.getDeclaringClass().getPackageName());
         f.setAccessible(true);
         return (ClassLoader) f.get(gameLoader);
      } catch (Throwable ignored) {
         return ClassLoader.getSystemClassLoader();
      }
   }

   private static void writeFallbackClassLoader(ClassLoader gameLoader, PayloadClassLoader pcl) throws Exception {
      Method setter = null;
      Class<?> cur = gameLoader.getClass();
      while (cur != null && setter == null) {
         try {
            setter = cur.getDeclaredMethod("setFallbackClassLoader", ClassLoader.class);
         } catch (NoSuchMethodException ignored) {
            cur = cur.getSuperclass();
         }
      }
      if (setter != null) {
         openPackageToAgent(setter.getDeclaringClass().getModule(), setter.getDeclaringClass().getPackageName());
         setter.setAccessible(true);
         setter.invoke(gameLoader, pcl);
         return;
      }
      Field f = findFallbackField(gameLoader.getClass());
      if (f != null) {
         openPackageToAgent(f.getDeclaringClass().getModule(), f.getDeclaringClass().getPackageName());
         f.setAccessible(true);
         f.set(gameLoader, pcl);
      }
   }

   private static void openPackageToAgent(Module ownerMod, String pkg) {
      Instrumentation inst = instrumentation;
      if (inst == null || ownerMod == null || !ownerMod.isNamed() || pkg == null) return;
      try {
         Module self = PatchAgent.class.getModule();
         inst.redefineModule(
            ownerMod,
            Set.of(),
            Map.of(pkg, Set.of(self)),
            Map.of(pkg, Set.of(self)),
            Set.of(),
            Map.of()
         );
      } catch (Throwable ignored) {
      }
   }

   public static void ensureModuleReads(Module targetModule, Module payloadUnnamed) {
      Instrumentation inst = instrumentation;
      if (inst == null || targetModule == null || !targetModule.isNamed() || payloadUnnamed == null) {
         return;
      }
      if (!bridgedModules.add(targetModule)) {
         return;
      }
      try {
         inst.redefineModule(
            targetModule,
            Set.of(payloadUnnamed),
            Map.of(),
            Map.of(),
            Set.of(),
            Map.of()
         );
      } catch (Throwable t) {
         bridgedModules.remove(targetModule);
         System.err.println("[Southside-Agent] redefineModule reads failed for " + targetModule.getName() + ": " + t);
      }
   }

   public static void openJdkModules(Instrumentation inst, Module targetModule) {
      if (inst == null || targetModule == null) return;
      try {
         Module javaBase = Object.class.getModule();
         inst.redefineModule(
            javaBase,
            Set.of(),
            Map.of("java.lang", Set.of(targetModule), "java.lang.invoke", Set.of(targetModule)),
            Map.of("java.lang", Set.of(targetModule), "java.lang.invoke", Set.of(targetModule)),
            Set.of(),
            Map.of()
         );
      } catch (Throwable ignored) {
      }
   }

   private static void installTransformerOnce(Instrumentation inst) {
      if (transformerInstalled.compareAndSet(false, true)) {
         PatchEngine engine = PatchEngine.getInstance();
         PatchRegistry.registerAll(engine);
         inst.addTransformer(new AgentTransformer(engine), true);
         System.out.println("[Southside-PatchEngine] Installed transformer with " + engine.targetInternalNames().size() + " target classes");
      }
   }

   private static int retransformLoadedTargets(Instrumentation inst) {
      PatchEngine engine = PatchEngine.getInstance();
      Set<String> targets = engine.targetInternalNames();
      Map<String, Class<?>> loadedByInternal = new LinkedHashMap<>();
      for (Class<?> cls : inst.getAllLoadedClasses()) {
         if (cls == null || cls.isArray() || cls.isPrimitive()) continue;
         String internal = cls.getName().replace('.', '/');
         if (targets.contains(internal)) {
            loadedByInternal.put(internal, cls);
         }
      }

      PayloadClassLoader pcl = payloadLoader;
      int ok = 0;
      int fail = 0;
      for (Map.Entry<String, Class<?>> entry : loadedByInternal.entrySet()) {
         Class<?> cls = entry.getValue();
         if (!inst.isModifiableClass(cls)) {
            System.err.println("[Southside-PatchEngine] Target class not modifiable: " + cls.getName());
            fail++;
            continue;
         }
         if (pcl != null) {
            ensureModuleReads(cls.getModule(), pcl.getUnnamedModule());
         }
         try {
            inst.retransformClasses(cls);
            ok++;
         } catch (Throwable t) {
            fail++;
            System.err.println("[Southside-PatchEngine] Retransform failed for " + cls.getName() + ": " + t);
            t.printStackTrace(System.err);
         }
      }
      System.out.println("[Southside-PatchEngine] Retransform complete: "
         + ok + " ok, " + fail + " failed, " + (targets.size() - loadedByInternal.size()) + " deferred");
      return ok;
   }

   private static final class AgentTransformer implements ClassFileTransformer {
      private final PatchEngine engine;

      AgentTransformer(PatchEngine engine) {
         this.engine = engine;
      }

      @Override
      public byte[] transform(
         Module module,
         ClassLoader loader,
         String className,
         Class<?> classBeingRedefined,
         ProtectionDomain protectionDomain,
         byte[] classfileBuffer
      ) {
         if (className == null || classfileBuffer == null) return null;

         if (loader != null && className.startsWith("net/minecraft/")) {
            PayloadClassLoader pcl = ensurePayloadBridgeInstalled(loader);
            if (pcl != null && module != null && module.isNamed()) {
               ensureModuleReads(module, pcl.getUnnamedModule());
            }
         }

         if (!this.engine.hasTarget(className)) {
            return null;
         }

         ClassLoader resolveLoader = loader;
         if (resolveLoader == null && classBeingRedefined != null) {
            resolveLoader = classBeingRedefined.getClassLoader();
         }
         if (classBeingRedefined != null) {
            PayloadClassLoader pcl = payloadLoader;
            if (pcl != null) {
               ensureModuleReads(classBeingRedefined.getModule(), pcl.getUnnamedModule());
            }
         }
         return this.engine.transformBytes(resolveLoader, className, classfileBuffer);
      }
   }
}
