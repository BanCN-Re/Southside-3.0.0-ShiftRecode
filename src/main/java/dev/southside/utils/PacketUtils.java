package dev.southside.utils;

import com.google.common.reflect.TypeToken;
import dev.southside.Southside;
import java.util.HashMap;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.ServerboundPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.world.InteractionHand;

public class PacketUtils implements IMinecraft {
   public static int noPositionMoveTicks = 0;
   public static final HashMap<Class<?>, PacketFlow> packetSideCache = new HashMap<>();

   public static void interactItemWithRotation(Rotation rotation) {
      if (mc.gameMode != null) {
         Rotation currentRotation = RotationManager.currentRotation;
         Rotation rotation2 = new Rotation(currentRotation.yaw, currentRotation.pitch, currentRotation.targetPosition, currentRotation.sourcePosition);
         RotationManager.currentRotation = rotation;
         mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
         RotationManager.currentRotation = rotation2;
      }
   }

   public static void sendOrApplyDirect(Packet packet) {
      try {
         if (mc.getConnection() == null) {
            return;
         }

         PacketFlow networkSide = getNetworkSide(packet.getClass());
         switch (networkSide) {
            case CLIENTBOUND:
               packet.handle(mc.getConnection());
               break;
            case SERVERBOUND:
               if (mc.getConnection() != null) {
                  mc.getConnection().getConnection().send(packet, null);
                  Object obj = Southside.INSTANCE.getEventBus().dispatch(new PacketSentEvent(packet));
               }
         }
      } catch (RunningOnDifferentThreadException e) {
      } catch (Throwable e2) {
         Southside.LOGGER.error("Unexpected error in PacketUtils", e2);
      }
   }

   public static void sendSequencedPacket(PredictiveAction sequencedPacketCreator) {
      dev.southside.patch.McAccess.startPrediction(mc.gameMode, mc.level, sequencedPacketCreator);
   }

   public static void sendOrApplyPacket(Packet packet) {
      try {
         if (mc.getConnection() == null) {
            return;
         }

         PacketFlow networkSide = getNetworkSide(packet.getClass());
         switch (networkSide) {
            case CLIENTBOUND:
               packet.handle(mc.getConnection());
               break;
            case SERVERBOUND:
               sendPacket(packet);
         }
      } catch (RunningOnDifferentThreadException e) {
      } catch (Throwable e2) {
         Southside.LOGGER.error("Unexpected error in PacketUtils", e2);
      }
   }

   public static void sendPacketDirect(Packet<?> packet) {
      if (mc.getConnection() != null) {
         mc.getConnection().getConnection().send(packet, null);
         Southside.INSTANCE.getEventBus().dispatch(new PacketSentEvent(packet));
      }
   }

   public static PacketFlow getNetworkSide(Class<?> clazz) {
      if (packetSideCache.containsKey(clazz)) {
         return packetSideCache.get(clazz);
      }

      PacketFlow clientbound = PacketFlow.CLIENTBOUND;

      try {
         TypeToken typeToken = TypeToken.of(clazz).resolveType(Packet.class.getTypeParameters()[0]);
         if (typeToken.isSubtypeOf(ServerboundPacketListener.class)) {
            clientbound = PacketFlow.SERVERBOUND;
         }
      } catch (Throwable e) {
      }

      packetSideCache.put(clazz, clientbound);
      return clientbound;
   }

   public static boolean isImportantPacket(Packet packet) {
      return !(packet instanceof ClientboundPlayerChatPacket)
         && !(packet instanceof ClientboundSetDisplayObjectivePacket)
         && !(packet instanceof ClientboundSetEquipmentPacket)
         && !(packet instanceof ClientboundClearTitlesPacket)
         && !(packet instanceof ClientboundSetTitleTextPacket)
         && !(packet instanceof ClientboundBossEventPacket)
         && !(packet instanceof ClientboundRemoveEntitiesPacket)
         && !(packet instanceof ClientboundSetHealthPacket)
         && !(packet instanceof ClientboundSetObjectivePacket)
         && !(packet instanceof ClientboundResetScorePacket)
         && !(packet instanceof ClientboundSetScorePacket)
         && !(packet instanceof ClientboundSetSubtitleTextPacket)
         && !(packet instanceof ClientboundSetTitlesAnimationPacket)
         && !(packet instanceof ClientboundSoundPacket)
         && !(packet instanceof ClientboundSoundEntityPacket)
         && !(packet instanceof ClientboundRotateHeadPacket)
         && !(packet instanceof ClientboundMoveEntityPacket)
         && !(packet instanceof ClientboundTeleportEntityPacket)
         && !(packet instanceof ClientboundEntityPositionSyncPacket)
         && !(packet instanceof ClientboundKeepAlivePacket)
         && !(packet instanceof ClientboundDamageEventPacket);
   }

   public static void trackMovementPacket(Packet<?> packet) {
      if (packet instanceof ServerboundMovePlayerPacket playerMoveC2SPacket) {
         if (playerMoveC2SPacket.hasPosition()) {
            noPositionMoveTicks = 0;
         } else {
            noPositionMoveTicks++;
         }
      }
   }

   public static void sendPacket(Packet packet) {
      if (mc.getConnection() != null) {
         mc.getConnection().send(packet);
      }
   }
}
