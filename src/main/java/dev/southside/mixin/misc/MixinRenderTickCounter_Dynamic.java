package dev.southside.mixin.misc;

import dev.southside.utils.TimerSpeedManager;
import net.minecraft.client.DeltaTracker.Timer;
import dev.southside.utils.ITickCounterAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Timer.class)
public class MixinRenderTickCounter_Dynamic implements ITickCounterAccessor {
   @Mutable
   @Shadow
   @Final
   public float msPerTick;
   @Shadow
   public float deltaTicks;

   @Inject(
      method = "advanceGameTime(J)I",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/DeltaTracker$Timer;lastMs:J", opcode = 181)
   )
   private void onBeginRenderTickField(long l, CallbackInfoReturnable<Integer> cir) {
      this.deltaTicks = this.deltaTicks * TimerSpeedManager.getTimerSpeed();
   }

   @Override
   public void setTickTime(float f) {
      this.msPerTick = f;
   }
}
