package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.TransferOrigin;
import dev.southside.utils.CancellableEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

public class DirectionEvent extends CancellableEvent {
   @SerializedName("direction")
   public TransferOrigin direction;
   @SerializedName("packet")
   public Packet packet;
   @SerializedName("clientConnection")
   public Connection clientConnection;

   public DirectionEvent(TransferOrigin transferOrigin, Packet<?> packet2, Connection connection) {
      this.direction = transferOrigin;
      this.packet = packet2;
      this.clientConnection = connection;
   }

   public void setPacket(Packet<?> packet2) {
      this.packet = packet2;
   }

   public TransferOrigin getDirection() {
      return this.direction;
   }

   public boolean isValid() {
      return this.direction == TransferOrigin.SEND;
   }

   public Packet<?> getPacket() {
      return this.packet;
   }

   public Connection getClientConnection() {
      return this.clientConnection;
   }
}
