package dev.southside.patch;

import dev.southside.Southside;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Final bootstrap executed inside Minecraft's GameContentClassLoader.
 * Works identically for both hot-injection (from SouthsideBridge.dll) and
 * premain (-javaagent:Southside.jar).
 */
public final class DllBootstrap {
   private static final Logger LOGGER = LogManager.getLogger("Southside-Bootstrap");
   private static final AtomicBoolean STARTED = new AtomicBoolean(false);
   private static final AtomicBoolean CLIENT_INITIALIZED = new AtomicBoolean(false);

   private DllBootstrap() {
   }

   /**
    * Entry point called by GameLoaderBridge when hot-injected into an already-running Minecraft.
    */
   public static void start(String extractedJarPath) {
      if (!STARTED.compareAndSet(false, true)) {
         LOGGER.info("DllBootstrap.start ignored (already started)");
         return;
      }
      LOGGER.info("DllBootstrap.start jar={} loader={}", extractedJarPath, DllBootstrap.class.getClassLoader());

      try {
         if (extractedJarPath != null && !extractedJarPath.isBlank()) {
            PayloadResources.registerJar(java.nio.file.Path.of(extractedJarPath));
         }
         // 1. Ensure embedded lwjgl_nanovg.dll is extracted and loaded before NanoVG initializes
         PayloadResources.ensureNanoVgNativeLoaded();

         // 2. Schedule Render-thread Southside initialization
         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            mc.execute(DllBootstrap::initializeOnRenderThread);
         } else {
            LOGGER.info("Minecraft instance not yet created; will initialize on first game init/tick");
         }
      } catch (Throwable t) {
         LOGGER.error("DllBootstrap.start failed", t);
      }
   }

   /**
    * Called either from hot-inject mc.execute(...) OR from Minecraft init/first-tick hook in -javaagent mode.
    */
   public static void ensureClientInitialized() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) return;
      if (CLIENT_INITIALIZED.get()) return;
      if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
         initializeOnRenderThread();
      } else {
         mc.execute(DllBootstrap::initializeOnRenderThread);
      }
   }

   private static void initializeOnRenderThread() {
      if (!CLIENT_INITIALIZED.compareAndSet(false, true)) {
         return;
      }
      try {
         PayloadResources.ensureNanoVgNativeLoaded();
         McAccess.ensureMainTargetStencil();
         refreshHotAttachAssetsIfNeeded();

         if (Southside.INSTANCE == null) {
            new Southside(null);
         }
         Southside.INSTANCE.bootstrapRuntime();
         dev.southside.patch.hooks.RenderHooks.attachWingsToExistingAvatarRenderers();

         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            if (mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
               mc.setScreen(new dev.southside.gui.ModdedMainMenu());
            }
            mc.updateTitle();
         }
         LOGGER.info("Southside 0-Mixin runtime initialized cleanly on Render thread.");
      } catch (Throwable t) {
         CLIENT_INITIALIZED.set(false);
         LOGGER.error("Failed to initialize Southside on Render thread", t);
      }
   }

   /**
    * In hot-attach mode (attached after Minecraft already completed initial resource reload),
    * refresh ShaderManager and SoundManager directly on the Render thread (~20ms, zero
    * loading screen flash) so southside:blur post-effect shaders and southside:* sounds
    * are immediately available without requiring a manual F3+T reload.
    */
   private static void refreshHotAttachAssetsIfNeeded() {
      if ("neoforge".equals(System.getProperty("southside.patcher.mode"))) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.getResourceManager() == null) {
         return;
      }
      // Only needed if initial reload already finished (overlay == null, hot-attach into running game)
      if (mc.getOverlay() != null) {
         return;
      }
      try {
         var rm = mc.getResourceManager();
         var profiler = net.minecraft.util.profiling.InactiveProfiler.INSTANCE;
         var sm = mc.getShaderManager();
         if (sm != null) {
            Object configs = McAccess.invoke(
               net.minecraft.client.renderer.ShaderManager.class, sm, "prepare",
               new Class<?>[]{net.minecraft.server.packs.resources.ResourceManager.class, net.minecraft.util.profiling.ProfilerFiller.class},
               rm, profiler
            );
            if (configs != null) {
               McAccess.invoke(
                  net.minecraft.client.renderer.ShaderManager.class, sm, "apply",
                  new Class<?>[]{configs.getClass(), net.minecraft.server.packs.resources.ResourceManager.class, net.minecraft.util.profiling.ProfilerFiller.class},
                  configs, rm, profiler
               );
               LOGGER.info("Hot-attach refreshed ShaderManager (southside:blur shader ready)");
            }
         }
      } catch (Throwable t) {
         LOGGER.warn("Hot-attach ShaderManager refresh skipped: {}", t.toString());
      }
      try {
         var rm = mc.getResourceManager();
         var profiler = net.minecraft.util.profiling.InactiveProfiler.INSTANCE;
         var snd = mc.getSoundManager();
         if (snd != null) {
            Object preps = McAccess.invoke(
               net.minecraft.client.sounds.SoundManager.class, snd, "prepare",
               new Class<?>[]{net.minecraft.server.packs.resources.ResourceManager.class, net.minecraft.util.profiling.ProfilerFiller.class},
               rm, profiler
            );
            if (preps != null) {
               McAccess.invoke(
                  net.minecraft.client.sounds.SoundManager.class, snd, "apply",
                  new Class<?>[]{preps.getClass(), net.minecraft.server.packs.resources.ResourceManager.class, net.minecraft.util.profiling.ProfilerFiller.class},
                  preps, rm, profiler
               );
               LOGGER.info("Hot-attach refreshed SoundManager (southside sounds ready)");
            }
         }
      } catch (Throwable t) {
         LOGGER.warn("Hot-attach SoundManager refresh skipped: {}", t.toString());
      }
   }
}
