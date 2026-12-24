package dev.southside.patch;

import dev.southside.Southside;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class DllBootstrap {
   private static final Logger LOGGER = LogManager.getLogger("Southside-Bootstrap");
   private static final AtomicBoolean STARTED = new AtomicBoolean(false);
   private static final AtomicBoolean CLIENT_INITIALIZED = new AtomicBoolean(false);

   private DllBootstrap() {
   }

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
         PayloadResources.ensureNanoVgNativeLoaded();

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

         if (Southside.INSTANCE == null) {
            new Southside();
         }
         Southside.INSTANCE.bootstrapRuntime();
         dev.southside.patch.hooks.RenderHooks.attachWingsToExistingAvatarRenderers();

         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
               mc.gui.setScreen(new dev.southside.gui.ModdedMainMenu());
            }
            mc.updateTitle();
            // The game is already loaded: a reload picks up our shaders, textures, sounds and language files
            if ("attach".equals(System.getProperty(PatchAgent.MODE_PROPERTY))) {
               mc.reloadResourcePacks();
            }
         }
         LOGGER.info("Southside initialized");
      } catch (Throwable t) {
         CLIENT_INITIALIZED.set(false);
         LOGGER.error("Failed to initialize Southside on Render thread", t);
      }
   }
}
