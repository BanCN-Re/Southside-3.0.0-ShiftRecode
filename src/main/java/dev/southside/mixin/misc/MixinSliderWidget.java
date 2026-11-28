package dev.southside.mixin.misc;

import dev.southside.utils.IMenuSliderAccessor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(AbstractSliderButton.class)
public abstract class MixinSliderWidget implements IMenuSliderAccessor {
   @Shadow
   protected double value;

   @Override
   public double menuValue() {
      return this.value;
   }
}
