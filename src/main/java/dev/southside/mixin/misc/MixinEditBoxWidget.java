package dev.southside.mixin.misc;

import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.IImeTextTarget;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractTextAreaWidget;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiLineEditBox.class)
public abstract class MixinEditBoxWidget extends AbstractTextAreaWidget implements IImeTextTarget {
   @Shadow
   @Final
   private MultilineTextField textField;
   @Shadow
   @Final
   private Font font;

   protected MixinEditBoxWidget(int n, int n2, int n3, int n4, Component text) {
      super(n, n2, n3, n4, text);
   }

   @Override
   public void commitText(String text) {
      if (this.isFocused() && this.active && this.visible) {
         this.textField.insertText(text);
      }
   }

   @Inject(method = "setFocused", at = @At("TAIL"))
   private void changeInputFocus(boolean flag, CallbackInfo ci) {
      if (flag) {
         ImeOverlayManager.INSTANCE.performAction(this);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(this);
      }
   }

   @Inject(method = "renderContents", at = @At("TAIL"))
   private void updateInputArea(GuiGraphics context, int n, int n2, float f, CallbackInfo ci) {
      if (this.isFocused() && this.active && this.visible) {
         int currentLineIndex = this.textField.getLineAtCursor();
         MixinEditBox_Substring line = (MixinEditBox_Substring)(Object)this.textField.getLineView(currentLineIndex);
         int n3 = this.getInnerLeft() + this.font.width(this.textField.value().substring(line.getBeginIndex(), this.textField.cursor()));
         int n4 = this.getInnerTop() + currentLineIndex * 9;
         ImeOverlayManager.INSTANCE.performAction(this, context, n3, n4, n3 + 1, n4 + 9 + 1);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(this);
      }
   }
}
