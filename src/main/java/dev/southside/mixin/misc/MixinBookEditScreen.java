package dev.southside.mixin.misc;

import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.IImeTextTarget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BookEditScreen.class)
public abstract class MixinBookEditScreen extends Screen implements IImeTextTarget {
   @Shadow
   private boolean isSigning;
   @Shadow
   private boolean isModified;
   @Shadow
   private String title;
   @Shadow
   @Final
   private TextFieldHelper pageEdit;
   @Shadow
   @Final
   private TextFieldHelper titleEdit;

   @Shadow
   protected abstract void clearDisplayCache();

   @Shadow
   protected abstract void updateButtonVisibility();

   protected MixinBookEditScreen(Component text) {
      super(text);
   }

   @Override
   public void commitText(String text) {
      if (this.isSigning) {
         this.titleEdit.insertText(text);
         this.isModified = true;
         this.updateButtonVisibility();
      } else {
         this.pageEdit.insertText(text);
         this.clearDisplayCache();
      }
   }

   @Inject(method = "renderCursor", at = @At("HEAD"))
   private void updatePageInputArea(GuiGraphics context, @Coerce Object obj, boolean flag, CallbackInfo ci) {
      MixinBookEditScreen_Position mixinBookEditScreen_Position = (MixinBookEditScreen_Position)obj;
      int n = mixinBookEditScreen_Position.getCursorX() + (this.width - 192) / 2 + 36;
      int n2 = mixinBookEditScreen_Position.getCursorY() + 32;
      ImeOverlayManager.INSTANCE.performAction(this, context, n, n2, n + 1, n2 + 9 + 1);
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void updateTitleInputArea(GuiGraphics context, int n, int n2, float f, CallbackInfo ci) {
      if (this.isSigning) {
         int n3 = Math.max(0, Math.min(this.title.length(), this.titleEdit.getCursorPos()));
         int n4 = (this.width - 192) / 2
            + 36
            + (114 - this.font.width(this.title + "_")) / 2
            + this.font.width(this.title.substring(0, n3));
         ImeOverlayManager.INSTANCE.performAction(this, context, n4, 50.0F, n4 + 1, 50 + 9 + 1);
      }
   }
}
