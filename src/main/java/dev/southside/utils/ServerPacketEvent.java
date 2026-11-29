package dev.southside.utils;

import net.minecraft.network.protocol.Packet;

public class ServerPacketEvent extends CancellableEvent {
   public Packet packet;

   public ServerPacketEvent(Packet packet2) {
      this.packet = packet2;
   }

   public Packet getPacket() {
      return this.packet;
   }
}
