package dev.southside.mixin.render;

import dev.southside.utils.heypixel.VIPList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Language.class)
public abstract class MixinLanguage {
   @Inject(method = "getVisualOrder(Ljava/util/List;)Ljava/util/List;", at = @At("RETURN"), cancellable = true)
   private void onReorderReturn(CallbackInfoReturnable<List<FormattedCharSequence>> cir) {
      List returnValue = (List)cir.getReturnValue();
      ArrayList list = new ArrayList();

      for (Object obj : returnValue) {
         FormattedCharSequence orderedText = (FormattedCharSequence)obj;
         if (orderedText != null) {
            list.add(new VIPList.Class5481Impl(orderedText));
         } else {
            list.add(null);
         }
      }

      cir.setReturnValue(list);
   }
}
