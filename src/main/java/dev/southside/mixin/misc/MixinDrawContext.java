package dev.southside.mixin.misc;

import dev.southside.render.MenuOverlayRenderer;
import dev.southside.utils.CustomMenuController;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class MixinDrawContext {
   @Inject(method = "enableScissor(IIII)V", at = @At("TAIL"))
   private void menuClipEnable(int minX, int minY, int maxX, int maxY, CallbackInfo ci) {
      if (CustomMenuController.isActive()) {
         MenuOverlayRenderer.setScreenRect(((GuiGraphics)(Object)this).peekScissorStack());
      }
   }

   @Inject(method = "disableScissor()V", at = @At("TAIL"))
   private void menuClipDisable(CallbackInfo ci) {
      if (CustomMenuController.isActive()) {
         MenuOverlayRenderer.setScreenRect(((GuiGraphics)(Object)this).peekScissorStack());
      }
   }
}
