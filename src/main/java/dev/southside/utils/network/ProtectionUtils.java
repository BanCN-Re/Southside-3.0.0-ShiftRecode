package dev.southside.utils.network;

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProtectionUtils {
   private static final Logger LOGGER = LoggerFactory.getLogger(ProtectionUtils.class);

   public static <T extends PacketListener> void handleSafely(Packet<T> packet, T listener) {
      if (packet instanceof ClientboundSetPlayerTeamPacket teamPacket && listener instanceof ClientGamePacketListener clientListener) {
         handleTeamPacketSafely(teamPacket, clientListener);
         return;
      }

      try {
         packet.handle(listener);
      } catch (NullPointerException error) {
         LOGGER.warn("Safely suppressed NullPointerException while handling packet {}: {}", packet, error.getMessage());
      }
   }

   private static void handleTeamPacketSafely(ClientboundSetPlayerTeamPacket packet, ClientGamePacketListener listener) {
      try {
         packet.handle(listener);
      } catch (IllegalStateException var4) {
         LOGGER.warn("Failed to handle team packet: {}", var4.getMessage());
      } catch (NullPointerException var5) {
         LOGGER.warn("Safely suppressed NullPointerException while handling team packet: {}", var5.getMessage());
      } catch (Exception var6) {
         LOGGER.error("Error handling team packet", var6);
      }
   }
}
