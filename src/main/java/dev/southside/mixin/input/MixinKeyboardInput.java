package dev.southside.mixin.input;

import dev.southside.Southside;
import dev.southside.event.events.ForwardEvent;
import dev.southside.utils.KeyboardInputEvent;
import dev.southside.utils.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.Rotation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class MixinKeyboardInput extends ClientInput {
   @Shadow
   @Final
   private Options options;

   @Inject(method = "tick()V", at = @At("TAIL"), allow = 1)
   private void onTickTail(CallbackInfo ci) {
      this.keyPresses = new Input(
         this.options.keyUp.isDown(),
         this.options.keyDown.isDown(),
         this.options.keyLeft.isDown(),
         this.options.keyRight.isDown(),
         this.options.keyJump.isDown(),
         this.options.keyShift.isDown(),
         this.options.keySprint.isDown()
      );
      this.updateMovementFromInput();
      ForwardEvent forwardEvent = (ForwardEvent)Southside.INSTANCE
         .getEventBus()
         .postCancellableEvent(
            new ForwardEvent(
               this.keyPresses.forward(),
               this.keyPresses.backward(),
               this.keyPresses.left(),
               this.keyPresses.right(),
               this.keyPresses.shift(),
               this.keyPresses.jump(),
               this.keyPresses.sprint(),
               false
            )
         );
      this.keyPresses = new Input(forwardEvent.isForward(), forwardEvent.isBackward(), forwardEvent.isLeft(), forwardEvent.isRight(), forwardEvent.isJump(), forwardEvent.isSneak(), forwardEvent.isSprint());
      this.updateMovementFromInput();
      this.applyMoveFix(forwardEvent);
      this.updateMovementFromInput();
      Southside.INSTANCE.getEventBus().postEvent(new KeyboardInputEvent());
   }

   @Shadow
   private static float calculateImpulse(boolean flag, boolean flag2) {
      return 0.0F;
   }

   @Unique
   private void applyMoveFix(ForwardEvent forwardEvent) {
      if (!forwardEvent.isModified()
         && Minecraft.getInstance().player != null
         && !RotationManager.isValidEx()
         && RotationManager.isValid()
         && RotationManager.getCurrentRotation() != null) {
         Rotation activeRotation = RotationManager.getActiveRotation();
         float rawForward = calculateImpulse(this.keyPresses.forward(), this.keyPresses.backward());
         float rawLeft = calculateImpulse(this.keyPresses.left(), this.keyPresses.right());
         float f = Math.max(Math.abs(rawForward), Math.abs(rawLeft));
         double d = MovementUtils.evaluate(MovementUtils.computeFloat(rawForward, rawLeft) - activeRotation.yaw);
         double d2 = Math.abs(d);
         float f2 = 0.0F;
         float f3 = 0.0F;
         if (d2 <= 67.5) {
            f2++;
         } else if (d2 >= 112.5) {
            f2--;
         }

         if (d >= 22.5 && d <= 157.5) {
            f3--;
         } else if (d <= -22.5 && d >= -157.5) {
            f3++;
         }

         f2 *= f;
         f3 *= f;
         this.keyPresses = new Input(
            f2 == 1.0F, f2 != 1.0F && f2 != 0.0F, f3 == 1.0F, f3 != 1.0F && f3 != 0.0F, forwardEvent.isJump(), forwardEvent.isSneak(), forwardEvent.isSprint()
         );
      }
   }

   @Unique
   private void updateMovementFromInput() {
      float forward = calculateImpulse(this.keyPresses.forward(), this.keyPresses.backward());
      float left = calculateImpulse(this.keyPresses.left(), this.keyPresses.right());
      this.moveVector = new Vec2(left, forward).normalized();
   }
}
