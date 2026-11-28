package dev.southside.mixin.misc;

import dev.southside.utils.heypixel.VIPList;
import net.minecraft.client.GuiMessage.Line;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Line.class)
public class MixinChatHudLine_Visible {
   @Mutable
   @Shadow
   @Final
   private FormattedCharSequence content;

   @Inject(
      method = "Lnet/minecraft/client/GuiMessage$Line;<init>(ILnet/minecraft/util/FormattedCharSequence;Lnet/minecraft/client/GuiMessageTag;Z)V",
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/GuiMessage$Line;content:Lnet/minecraft/util/FormattedCharSequence;",
         opcode = 181,
         shift = Shift.AFTER
      )
   )
   private void onInitField(int n, FormattedCharSequence orderedText, GuiMessageTag messageIndicator, boolean flag, CallbackInfo ci) {
      this.content = new VIPList.Class5481Impl(this.content);
   }
}
