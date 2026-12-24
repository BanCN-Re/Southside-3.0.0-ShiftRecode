package dev.southside.patch;

import dev.southside.asm.AsmUtils;
import dev.southside.asm.PatchEngine;
import dev.southside.asm.PatchRegistry;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Java agent entry point for running without the mod in {@code mods/}:
 *  - premain:   -javaagent:Southside-Launcher.jar (patches classes as they load)
 *  - agentmain: JDK Attach API, into an already running Minecraft 26.4 Fabric client.
 *
 * The agent itself runs on the system class loader and only touches ASM and the patch engine. The
 * client is added to Fabric's Knot class path, so the game loads it as it would a mod. The two sides
 * share nothing but system properties.
 */
public final class PatchAgent {
   /** "fabric" when loaded as a mod, "agent" for -javaagent, "attach" for hot attach. */
   public static final String MODE_PROPERTY = "southside.patcher.mode";
   public static final String JAR_PROPERTY = "southside.agent.jar";

   private static final String MINECRAFT = "net.minecraft.client.Minecraft";
   private static final String LAUNCHER_BASE = "net.fabricmc.loader.impl.launch.FabricLauncherBase";
   private static final AtomicBoolean TRANSFORMER_INSTALLED = new AtomicBoolean(false);
   private static final AtomicBoolean ATTACHED = new AtomicBoolean(false);
   private static final AtomicBoolean ON_CLASS_PATH = new AtomicBoolean(false);
   private static volatile Path agentJar;

   private PatchAgent() {
   }

   public static void premain(String args, Instrumentation inst) {
      agentJar = resolveJar(args);
      System.setProperty(MODE_PROPERTY, "agent");
      log("premain, jar=" + agentJar);
      installTransformer(inst);
   }

   public static void agentmain(String args, Instrumentation inst) {
      String mode = System.getProperty(MODE_PROPERTY);
      if (mode != null || !ATTACHED.compareAndSet(false, true)) {
         log("Southside is already present in this JVM (" + mode + "); nothing to do");
         return;
      }

      agentJar = resolveJar(args);
      log("attach, jar=" + agentJar);
      try {
         Class<?> minecraft = findLoadedClass(inst, MINECRAFT);
         if (minecraft == null) {
            System.setProperty(MODE_PROPERTY, "agent");
            installTransformer(inst);
            log("Minecraft is not loaded yet; patching as classes load");
            return;
         }

         ClassLoader game = minecraft.getClassLoader();
         requireOpenGl(game);
         addToGameClassPath(inst);
         System.setProperty(MODE_PROPERTY, "attach");
         installTransformer(inst);
         retransformLoadedTargets(inst);

         Class<?> bootstrap = Class.forName("dev.southside.patch.DllBootstrap", true, game);
         bootstrap.getMethod("start", String.class).invoke(null, agentJar.toString());
      } catch (Throwable t) {
         // Lets a second attempt run, e.g. after switching the graphics API
         ATTACHED.set(false);
         System.clearProperty(MODE_PROPERTY);
         System.err.println("[Southside-Agent] attach failed: " + t.getMessage());
         t.printStackTrace(System.err);
         throw new IllegalStateException(t.getMessage(), t);
      }
   }

   /** The client draws with raw OpenGL, and a running game cannot change its graphics backend. */
   private static void requireOpenGl(ClassLoader game) throws ReflectiveOperationException {
      Class<?> renderSystem = Class.forName("com.mojang.blaze3d.systems.RenderSystem", false, game);
      Object device = renderSystem.getMethod("getDevice").invoke(null);
      Field field = device.getClass().getDeclaredField("backend");
      field.setAccessible(true);
      String backend = field.get(device).getClass().getName();
      if (!backend.startsWith("com.mojang.renderpearl.backend.opengl.")) {
         throw new IllegalStateException("游戏当前不是 OpenGL 后端。请在 视频设置 中把图形 API 改为 OpenGL，重启游戏后再附加。 (backend: " + backend + ")");
      }
   }

   private static void addToGameClassPath(Instrumentation inst) throws ReflectiveOperationException {
      if (!ON_CLASS_PATH.compareAndSet(false, true)) {
         return;
      }
      if (agentJar == null) {
         throw new IllegalStateException("Cannot locate the agent jar");
      }
      Class<?> base = findLoadedClass(inst, LAUNCHER_BASE);
      if (base == null) {
         throw new IllegalStateException("This is not a Fabric client: " + LAUNCHER_BASE + " is not loaded");
      }
      Object launcher = base.getMethod("getLauncher").invoke(null);
      Class<?> api = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncher", false, base.getClassLoader());
      Method add = api.getMethod("addToClassPath", Path.class, String[].class);
      System.setProperty(JAR_PROPERTY, agentJar.toString());
      add.invoke(launcher, agentJar, new String[0]);
      log("added to the game class path");
   }

   private static Path resolveJar(String args) {
      try {
         Path path = args != null && !args.isBlank()
            ? Path.of(args.trim())
            : Path.of(PatchAgent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
         return Files.isRegularFile(path) ? path.toAbsolutePath() : null;
      } catch (Exception e) {
         return null;
      }
   }

   private static Class<?> findLoadedClass(Instrumentation inst, String name) {
      for (Class<?> type : inst.getAllLoadedClasses()) {
         if (name.equals(type.getName())) {
            return type;
         }
      }
      return null;
   }

   private static void installTransformer(Instrumentation inst) {
      if (TRANSFORMER_INSTALLED.compareAndSet(false, true)) {
         PatchEngine engine = PatchEngine.getInstance();
         PatchRegistry.registerAll(engine);
         inst.addTransformer(new AgentTransformer(engine, inst), true);
         log("patching " + engine.targetInternalNames().size() + " classes");
      }
   }

   private static void retransformLoadedTargets(Instrumentation inst) {
      Set<String> targets = PatchEngine.getInstance().targetInternalNames();
      List<Class<?>> loaded = new ArrayList<>();
      for (Class<?> type : inst.getAllLoadedClasses()) {
         if (!type.isArray() && targets.contains(type.getName().replace('.', '/')) && inst.isModifiableClass(type)) {
            loaded.add(type);
         }
      }

      int failed = 0;
      for (Class<?> type : loaded) {
         try {
            inst.retransformClasses(type);
         } catch (Throwable t) {
            failed++;
            System.err.println("[Southside-Agent] retransform failed for " + type.getName() + ": " + t);
         }
      }
      log("retransformed " + (loaded.size() - failed) + " classes, " + failed + " failed, "
         + (targets.size() - loaded.size()) + " not loaded yet");
   }

   private static void log(String message) {
      System.out.println("[Southside-Agent] " + message);
   }

   private static final class AgentTransformer implements ClassFileTransformer {
      private final PatchEngine engine;
      private final Instrumentation inst;

      AgentTransformer(PatchEngine engine, Instrumentation inst) {
         this.engine = engine;
         this.inst = inst;
      }

      @Override
      public byte[] transform(ClassLoader loader, String name, Class<?> redefined, ProtectionDomain domain, byte[] bytes) {
         if (name == null || !this.engine.hasTarget(name)) {
            return null;
         }
         // With -javaagent, the first patched game class is the earliest point Knot surely exists
         if ("agent".equals(System.getProperty(MODE_PROPERTY)) && name.startsWith("net/minecraft/") && !ON_CLASS_PATH.get()) {
            try {
               addToGameClassPath(this.inst);
            } catch (ReflectiveOperationException e) {
               System.err.println("[Southside-Agent] cannot reach the game class path: " + e);
               return null;
            }
         }

         synchronized (AsmUtils.MISSES) {
            AsmUtils.MISSES.clear();
            byte[] patched = this.engine.transformBytes(loader, name, bytes);
            AsmUtils.MISSES.forEach(miss -> System.err.println("[Southside-Agent] patch point not found in " + name + ": " + miss));
            return patched;
         }
      }
   }
}
