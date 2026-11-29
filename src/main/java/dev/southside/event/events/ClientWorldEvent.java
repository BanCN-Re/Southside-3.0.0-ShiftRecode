package dev.southside.event.events;

import net.minecraft.client.multiplayer.ClientLevel;

public class ClientWorldEvent {
   public ClientLevel clientWorld;

   public ClientLevel getClientWorld() {
      return this.clientWorld;
   }

   public ClientWorldEvent(ClientLevel world) {
      this.clientWorld = world;
   }
}
