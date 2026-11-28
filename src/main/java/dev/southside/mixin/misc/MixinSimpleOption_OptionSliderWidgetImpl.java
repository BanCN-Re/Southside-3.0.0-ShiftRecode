package dev.southside.mixin.misc;

import net.minecraft.client.OptionInstance.OptionInstanceSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(OptionInstanceSliderButton.class)
public interface MixinSimpleOption_OptionSliderWidgetImpl {
   @Invoker("applyUnsavedValue")
   void southside$applyPendingValue();
}
