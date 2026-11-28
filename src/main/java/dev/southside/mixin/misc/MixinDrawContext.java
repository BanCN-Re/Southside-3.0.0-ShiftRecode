package dev.southside.mixin.misc;

import dev.southside.render.MenuOverlayRenderer;
import dev.southside.utils.CustomMenuController;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class MixinDrawContext {
   @Inject(method = "applyScissor", at = @At("HEAD"))
   private void menuClip(ScreenRectangle screenRect, CallbackInfo ci) {
      if (CustomMenuController.isActive()) {
         MenuOverlayRenderer.setScreenRect(screenRect);
      }
   }
}
