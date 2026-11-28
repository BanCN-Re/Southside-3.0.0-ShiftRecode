package dev.southside.mixin.network;

import dev.southside.module.impl.misc.AntiNick;
import dev.southside.utils.CustomPayloadHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DiscardedPayload.class)
public class MixinCustomPayloadS2CPacket {
   @SuppressWarnings({"rawtypes", "unchecked"})
   @Inject(method = "codec(Lnet/minecraft/resources/Identifier;I)Lnet/minecraft/network/codec/StreamCodec;", at = @At("HEAD"), cancellable = true)
   private static <T extends FriendlyByteBuf> void provideSouthsidePayloadCodec(
      Identifier id, int maxSize, CallbackInfoReturnable<StreamCodec<T, DiscardedPayload>> cir
   ) {
      if (AntiNick.S2CEVENT_ID.equals(id) || CustomPayloadHelper.identifiers.contains(id)) {
         cir.setReturnValue((StreamCodec)CustomPayloadHelper.Class8710Impl.getPacketCodec(id));
      }
   }
}
