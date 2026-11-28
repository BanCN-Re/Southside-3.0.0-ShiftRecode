package dev.southside.mixin.misc;

import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.IImeTextTarget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignEditScreen.class)
public abstract class MixinAbstractSignEditScreen extends Screen implements IImeTextTarget {
   @Shadow
   @Final
   protected SignBlockEntity sign;
   @Shadow
   @Final
   private String[] messages;
   @Shadow
   private int line;
   @Shadow
   private TextFieldHelper signField;

   protected MixinAbstractSignEditScreen(Component text) {
      super(text);
   }

   @Override
   public void commitText(String text) {
      if (this.signField != null) {
         this.signField.insertText(text);
      }
   }

   @Inject(method = "renderSignText", at = @At("TAIL"))
   private void updateInputArea(GuiGraphics context, CallbackInfo ci) {
      if (this.signField != null) {
         String text = this.messages[this.line];
         int n = Math.max(0, Math.min(text.length(), this.signField.getCursorPos()));
         int n2 = this.font.width(text.substring(0, n)) - this.font.width(text) / 2;
         int n3 = (this.line - 2) * this.sign.getTextLineHeight();
         ImeOverlayManager.INSTANCE.performAction(this, context, n2, n3, n2 + 1, n3 + this.sign.getTextLineHeight());
      }
   }
}
