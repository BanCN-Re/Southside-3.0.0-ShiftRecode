package dev.southside.mixin.network;

import dev.southside.Southside;
import dev.southside.event.events.CustomPayloadEvent;
import dev.southside.utils.CustomPayloadHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class MixinClientCommonNetworkHandler {
   @Shadow
   @Final
   protected Minecraft minecraft;

   @Inject(
      method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onHandleCustomPayload(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
      if (packet.payload() instanceof CustomPayloadHelper.Class8710Impl payload) {
         PacketUtils.ensureRunningOnSameThread(packet, (ClientCommonPacketListenerImpl)(Object)this, this.minecraft.packetProcessor());
         Southside.INSTANCE.getEventBus().postEvent(new CustomPayloadEvent(payload));
         ci.cancel();
      }
   }

   @Inject(
      method = "onPacketError(Lnet/minecraft/network/protocol/Packet;Ljava/lang/Exception;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   public void onOnPacketExceptionHead(Packet packet, Exception e, CallbackInfo ci) {
      Southside.LOGGER.error("Unexpected error in ClientCommonNetworkHandlerMixin", e);
      ci.cancel();
   }
}
