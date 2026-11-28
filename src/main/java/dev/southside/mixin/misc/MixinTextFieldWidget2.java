package dev.southside.mixin.misc;

import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.IImeTextTarget;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public abstract class MixinTextFieldWidget2 implements IImeTextTarget {
   @Shadow
   @Final
   private Font font;
   @Shadow
   private boolean isEditable;
   @Shadow
   private int displayPos;

   @Override
   public void commitText(String text) {
      EditBox textField = (EditBox)(Object)this;
      if (textField.isFocused() && textField.active && textField.isVisible() && this.isEditable) {
         textField.insertText(text);
      }
   }

   @Inject(method = "setFocused", at = @At("TAIL"))
   private void changeInputFocus(boolean flag, CallbackInfo ci) {
      if (flag && this.isEditable) {
         ImeOverlayManager.INSTANCE.performAction(this);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(this);
      }
   }

   @Inject(method = "setEditable", at = @At("TAIL"))
   private void changeEditable(boolean flag, CallbackInfo ci) {
      if (!flag) {
         ImeOverlayManager.INSTANCE.performActionEx(this);
      }
   }

   @Inject(method = "renderWidget", at = @At("TAIL"))
   private void updateInputArea(GuiGraphics context, int n, int n2, float f, CallbackInfo ci) {
      EditBox textField = (EditBox)(Object)this;
      if (textField.isFocused() && textField.active && textField.isVisible() && this.isEditable) {
         int n3 = Math.max(this.displayPos, Math.min(textField.getValue().length(), textField.getCursorPosition()));
         int n4 = textField.getX()
            + (textField.isBordered() ? 4 : 0)
            + Math.min(textField.getInnerWidth(), this.font.width(textField.getValue().substring(this.displayPos, n3)));
         int n5 = textField.isBordered() ? textField.getY() + (textField.getHeight() - 8) / 2 : textField.getY();
         ImeOverlayManager.INSTANCE.performAction(this, context, n4, n5, n4 + 1, n5 + 9 + 1);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(this);
      }
   }
}
