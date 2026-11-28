package dev.southside.mixin.misc;

import dev.southside.utils.IImeTextTarget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BookEditScreen.class)
public abstract class MixinBookEditScreen extends Screen implements IImeTextTarget {
   @Shadow
   private MultiLineEditBox page;

   protected MixinBookEditScreen(Component text) {
      super(text);
   }

   @Override
   public void commitText(String text) {
      if (this.page instanceof IImeTextTarget target) {
         target.commitText(text);
      }
   }
}
