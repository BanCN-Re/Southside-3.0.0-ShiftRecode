package dev.southside.utils;

import net.minecraft.network.protocol.Packet;

public class PacketSentEvent {
   public Packet<?> packet;

   public PacketSentEvent(Packet<?> packet2) {
      this.packet = packet2;
   }

   public Packet<?> getPacket() {
      return this.packet;
   }
}
