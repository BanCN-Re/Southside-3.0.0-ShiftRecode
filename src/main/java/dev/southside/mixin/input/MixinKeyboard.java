package dev.southside.mixin.input;

import dev.southside.Southside;
import dev.southside.event.events.KeyCodeEvent;
import dev.southside.event.events.KeyPressEvent;
import dev.southside.render.ImeOverlayManager;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class MixinKeyboard {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "charTyped(JLnet/minecraft/client/input/CharacterEvent;)V", at = @At("HEAD"), cancellable = true)
   private void onUnicodeInput(long vg, CharacterEvent event, CallbackInfo ci) {
      if (vg == this.minecraft.getWindow().handle() && ImeOverlayManager.INSTANCE.isKeyDown(event.codepoint())) {
         ci.cancel();
      }
   }

   @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"))
   public void onKeyInput(long l, int action, KeyEvent event, CallbackInfo ci) {
      if (l == this.minecraft.getWindow().handle() && Minecraft.getInstance().screen == null) {
         int key = event.key();
         Southside.INSTANCE.getEventBus().dispatch(new KeyCodeEvent(key, event.scancode(), action, event.modifiers()));
         if (action == 1 && key != -1) {
            Southside.INSTANCE.getEventBus().dispatch(new KeyPressEvent(key));
         }
      }
   }
}
