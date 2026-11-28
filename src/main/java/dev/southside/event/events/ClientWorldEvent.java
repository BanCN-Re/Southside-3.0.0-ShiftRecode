package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import net.minecraft.client.multiplayer.ClientLevel;

public class ClientWorldEvent {
   @SerializedName("clientWorld")
   public ClientLevel clientWorld;

   public ClientLevel getClientWorld() {
      return this.clientWorld;
   }

   public ClientWorldEvent(ClientLevel world) {
      this.clientWorld = world;
   }
}
