package dev.southside.mixin.render;

import dev.southside.utils.heypixel.VIPList;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLanguage.class)
public class MixinTranslationStorage {
   @Inject(
      method = "getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;",
      at = @At("RETURN"),
      cancellable = true
   )
   private void onReorderReturn(CallbackInfoReturnable<FormattedCharSequence> cir) {
      FormattedCharSequence returnValue = (FormattedCharSequence)cir.getReturnValue();
      if (returnValue != null) {
         cir.setReturnValue(new VIPList.Class5481Impl(returnValue));
      }
   }
}
