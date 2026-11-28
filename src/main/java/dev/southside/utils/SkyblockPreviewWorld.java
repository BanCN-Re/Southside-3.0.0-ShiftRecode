package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import dev.southside.utils.SkyblockIslandTemplate.Entry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public final class SkyblockPreviewWorld {
   private static final String DEFAULT_TEXT = "southside-island";
   private static final int DEFAULT_INT = 65;
   private static final double DEFAULT_DOUBLE = 65.0;
   private static final double DEFAULT_DOUBLE_VALUE = 0.5;
   private static final double DEFAULT_DOUBLE_DATA = 64.25;
   private static final double DEFAULT_DOUBLE_REF = 1.1;
   private static final double DEFAULT_DOUBLE_PRIMARY = 0.5;
   private static final double DEFAULT_DOUBLE_SECONDARY = -2.5;
   private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);
   private static SkyblockPreviewWorld INSTANCE;
   private static SkyblockPreviewWorld INSTANCE2;
   @SerializedName("tempDirectory")
   private final Path tempDirectory;
   @SerializedName("joinedClientWorld")
   private boolean joinedClientWorld;
   @SerializedName("visitorSpawned")
   private boolean visitorSpawned;
   @SerializedName("visitor")
   private IslandVisitorEntity visitor;
   private static final long e = 200L;

   private SkyblockPreviewWorld(Path path) {
      this.tempDirectory = path;
   }

   public static void register() {
      if (REGISTERED.compareAndSet(false, true)) {
         NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> performAction(event.getServer()));
         NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> performActionEx());
         NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.level().getServer() != null) {
               performAction(player, player.level().getServer());
            }
         });
         NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> performAction(Minecraft.getInstance()));
      }
   }

   public static boolean isValid() {
      return INSTANCE != null;
   }

   public static void openScreen(Screen screen) {
      register();
      Minecraft instance = Minecraft.getInstance();
      if (INSTANCE == null && INSTANCE2 == null && instance.level == null) {
         try {
            Path path = Files.createTempDirectory("southside-island-");
            INSTANCE = new SkyblockPreviewWorld(path);
            Southside.LOGGER.info("Opening the menu island world in {}", path);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> performAction(path), "Southside-Island-Cleanup"));
            LevelStorageSource levelStorage = new LevelStorageSource(
               path, path.resolve("backups"), LevelStorageSource.parseValidator(path.resolve("allowed_symlinks.txt")), DataFixers.getDataFixer()
            );
            WorldOpenFlows integratedServerLoader = new WorldOpenFlows(instance, levelStorage);
            LevelSettings levelInfo = new LevelSettings(
               "southside-island", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(FeatureFlagSet.of()), WorldDataConfiguration.DEFAULT
            );
            WorldOptions generatorOptions = new WorldOptions(0L, false, false);
            integratedServerLoader.createFreshLevel("southside-island", levelInfo, generatorOptions, SkyblockPreviewWorld::getDimensionOptionsRegistryHolder, screen);
         } catch (Throwable e2) {
            SkyblockPreviewWorld skyblockPreviewWorld = INSTANCE;
            INSTANCE = null;
            Southside.LOGGER.error("Could not open the Southside island world", e2);
            if (skyblockPreviewWorld != null) {
               skyblockPreviewWorld.performActionAlt();
            }
         }
      }
   }

   private static WorldDimensions getDimensionOptionsRegistryHolder(Provider wrapperLookup) {
      Reference orThrow = wrapperLookup.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT);
      FlatLevelGeneratorSettings flatChunkGeneratorConfig = new FlatLevelGeneratorSettings(
         Optional.empty(), FlatLevelGeneratorSettings.getDefaultBiome(wrapperLookup.lookupOrThrow(Registries.BIOME)), List.of()
      );
      return ((WorldPreset)orThrow.value()).createWorldDimensions().replaceOverworldGenerator(wrapperLookup, new FlatLevelSource(flatChunkGeneratorConfig));
   }

   private static void performAction(MinecraftServer server) {
      SkyblockPreviewWorld skyblockPreviewWorld = INSTANCE;
      if (skyblockPreviewWorld != null) {
         INSTANCE = null;
         INSTANCE2 = skyblockPreviewWorld;
         if (server instanceof IIntegratedServerExt iintegratedserverext) {
            iintegratedserverext.southside$setSkipSaveOnShutdown(true);
         }

         ServerLevel overworld = server.overworld();
         performAction(overworld);
         overworld.setRespawnData(LevelData.RespawnData.of(overworld.dimension(), new BlockPos((int)Math.floor(0.5), 65, (int)Math.floor(-2.5)), 0.0F, 0.0F));
         Southside.LOGGER
            .info("Built the menu island at y={} ({} blocks)", 66, SkyblockIslandTemplate.getEntries().size() + SkyblockIslandTemplate.getEntriesValue().size());
      }
   }

   private static void performAction(ServerLevel world) {
      for (Entry entry : SkyblockIslandTemplate.getEntries()) {
         performAction(world, entry);
      }

      for (Entry entry2 : SkyblockIslandTemplate.getEntriesValue()) {
         performAction(world, entry2);
      }
   }

   private static void performAction(ServerLevel world, Entry entry) {
      BlockState state = entry.getState();
      if (state.hasProperty(LeavesBlock.PERSISTENT)) {
         state = (BlockState)state.setValue(LeavesBlock.PERSISTENT, true);
      }

      world.setBlock(entry.getPos().offset(0, 65, 0), state, 3);
   }

   private static void performAction(ServerPlayer player, MinecraftServer server) {
      if (INSTANCE2 != null) {
         ServerLevel overworld = server.overworld();
         if (player.level() == overworld) {
            player.teleportTo(overworld, 0.5, 65.0, -2.5, Set.of(), 0.0F, 22.0F, false);
            Southside.LOGGER.info("Moved {} onto the menu island", player.getName().getString());
         }
      }
   }

   private static void performAction(Minecraft client) {
      SkyblockPreviewWorld skyblockPreviewWorld = INSTANCE2;
      if (skyblockPreviewWorld != null) {
         if (client.level != null && client.player != null) {
            skyblockPreviewWorld.joinedClientWorld = true;
            if (!skyblockPreviewWorld.visitorSpawned) {
               skyblockPreviewWorld.performActionEx(client);
            }
         } else {
            if (skyblockPreviewWorld.joinedClientWorld) {
               performAction();
            }
         }
      }
   }

   private void performActionEx(Minecraft client) {
      GameProfile gameProfile = new GameProfile(client.player.getUUID(), client.player.getGameProfile().name());
      IslandVisitorEntity islandVisitorEntity = new IslandVisitorEntity(client.level, gameProfile, 0.5, 64.25, 1.1, 0.0F);
      client.level.addEntity(islandVisitorEntity);
      if (client.level.getEntity(islandVisitorEntity.getId()) == null) {
         Southside.LOGGER.warn("The client world refused the menu visitor entity");
      } else {
         this.visitor = islandVisitorEntity;
         this.visitorSpawned = true;
         Southside.LOGGER.info("Seated the menu visitor at {}, {}, {}", 0.5, 64.25, 1.1);
      }
   }

   private static void performAction() {
      SkyblockPreviewWorld skyblockPreviewWorld = INSTANCE2;
      if (skyblockPreviewWorld != null) {
         if (skyblockPreviewWorld.visitor != null) {
            skyblockPreviewWorld.visitor.performActionImpl();
            skyblockPreviewWorld.visitor = null;
         }

         skyblockPreviewWorld.joinedClientWorld = false;
         skyblockPreviewWorld.visitorSpawned = false;
         INSTANCE2 = null;
         INSTANCE = null;
         skyblockPreviewWorld.performActionAlt();
      }
   }

   private static void performActionEx() {
      SkyblockPreviewWorld skyblockPreviewWorld = INSTANCE2;
      SkyblockPreviewWorld skyblockPreviewWorld2 = INSTANCE;
      INSTANCE2 = null;
      INSTANCE = null;
      if (skyblockPreviewWorld != null) {
         skyblockPreviewWorld.joinedClientWorld = false;
         skyblockPreviewWorld.visitor = null;
         skyblockPreviewWorld.visitorSpawned = false;
         skyblockPreviewWorld.performActionAlt();
      }

      if (skyblockPreviewWorld2 != null) {
         skyblockPreviewWorld2.performActionAlt();
      }
   }

   private void performActionAlt() {
      Path tempDirectory2 = this.tempDirectory;
      Thread thread = new Thread(() -> {
         performAction(tempDirectory2);
         if (!Files.exists(tempDirectory2)) {
            Southside.LOGGER.info("Removed temporary island world at {}", tempDirectory2);
         }
      }, "Southside-Island-Cleanup");
      thread.setDaemon(true);
      thread.start();
   }

   private static void performAction(Path path) {
      for (int i = 0; i < 6; i++) {
         if (!Files.exists(path)) {
            return;
         }

         try (Stream<Path> stream = Files.walk(path)) {
            stream.sorted(Comparator.reverseOrder()).forEach(path2 -> {
               try {
                  Files.deleteIfExists(path2);
               } catch (IOException e2) {
               }
            });
         } catch (IOException e3) {
         }

         if (!Files.exists(path)) {
            return;
         }

         try {
            Thread.sleep(e);
         } catch (InterruptedException e4) {
            Thread.currentThread().interrupt();
            return;
         }
      }

      Southside.LOGGER.warn("Could not fully remove the temporary island world at {}", path);
   }
}
