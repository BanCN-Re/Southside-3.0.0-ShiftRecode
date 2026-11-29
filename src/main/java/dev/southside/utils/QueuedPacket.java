package dev.southside.utils;

import net.minecraft.network.protocol.Packet;

public class QueuedPacket {
   public final Packet packet;
   public final long queuedAt;

   public Packet getPacket() {
      return this.packet;
   }

   public long getQueuedAt() {
      return this.queuedAt;
   }

   public QueuedPacket(Packet<?> packet2) {
      this.packet = packet2;
      this.queuedAt = System.currentTimeMillis();
   }
}
