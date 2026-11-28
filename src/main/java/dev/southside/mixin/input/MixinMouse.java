package dev.southside.mixin.input;

import dev.southside.Southside;
import dev.southside.event.events.ButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MixinMouse {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "onPress(JIII)V", at = @At("TAIL"))
   private void onMouseButtonTail(long l, int n, int n2, int n3, CallbackInfo ci) {
      if (l == this.minecraft.getWindow().getWindow()) {
         Southside.INSTANCE.getEventBus().postEvent(new ButtonEvent(n, n2, n3));
      }
   }
}
