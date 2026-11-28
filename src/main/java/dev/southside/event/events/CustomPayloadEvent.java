package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class CustomPayloadEvent {
   @SerializedName("customPayload")
   public CustomPacketPayload customPayload;

   public CustomPayloadEvent(CustomPacketPayload customPayload2) {
      this.customPayload = customPayload2;
   }

   public CustomPacketPayload getCustomPayload() {
      return this.customPayload;
   }
}
