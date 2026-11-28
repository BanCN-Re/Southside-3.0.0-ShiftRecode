package dev.southside.mixin.network;

import dev.southside.Southside;
import dev.southside.utils.PacketDispatchHook;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MixinClientPlayNetworkHandler {
   @Inject(method = "handleBlockUpdate", at = @At("TAIL"))
   private void appliedBlock(ClientboundBlockUpdatePacket blockUpdateS2CPacket, CallbackInfo ci) {
      if (PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(blockUpdateS2CPacket));
      }
   }

   @Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"))
   private void appliedBlocks(ClientboundSectionBlocksUpdatePacket chunkDeltaUpdateS2CPacket, CallbackInfo ci) {
      if (PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(chunkDeltaUpdateS2CPacket));
      }
   }

   @Inject(method = "handleBlockChangedAck", at = @At("TAIL"))
   private void appliedSequence(ClientboundBlockChangedAckPacket playerActionResponseS2CPacket, CallbackInfo ci) {
      if (PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(playerActionResponseS2CPacket));
      }
   }

   @Inject(method = "handleMovePlayer", at = @At("TAIL"))
   private void appliedCorrection(ClientboundPlayerPositionPacket playerPositionLookS2CPacket, CallbackInfo ci) {
      if (PacketDispatchHook.isActive()) {
         PacketDispatchHook.performAction();
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(playerPositionLookS2CPacket));
      }
   }
}
