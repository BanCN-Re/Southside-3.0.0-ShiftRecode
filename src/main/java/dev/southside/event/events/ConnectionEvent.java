package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.TransferOrigin;
import dev.southside.utils.CancellableEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;

public class ConnectionEvent extends CancellableEvent {
   @SerializedName("connection")
   public Connection connection;
   @SerializedName("packetListener")
   public PacketListener packetListener;
   @SerializedName("packet")
   public Packet<?> packet;
   @SerializedName("direction")
   public TransferOrigin direction;

   public ConnectionEvent(Connection connection2, PacketListener packetListener2, Packet<?> packet2, TransferOrigin transferOrigin) {
      this.connection = connection2;
      this.packetListener = packetListener2;
      this.packet = packet2;
      this.direction = transferOrigin;
   }
}
