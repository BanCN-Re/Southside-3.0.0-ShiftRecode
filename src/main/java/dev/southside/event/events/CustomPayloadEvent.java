package dev.southside.event.events;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class CustomPayloadEvent {
   public CustomPacketPayload customPayload;

   public CustomPayloadEvent(CustomPacketPayload customPayload2) {
      this.customPayload = customPayload2;
   }

   public CustomPacketPayload getCustomPayload() {
      return this.customPayload;
   }
}
