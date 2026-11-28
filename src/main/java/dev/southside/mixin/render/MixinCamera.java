package dev.southside.mixin.render;

import dev.southside.Southside;
import dev.southside.module.impl.render.MotionCamera;
import dev.southside.module.impl.render.ViewClip;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class MixinCamera {
   @Unique
   private float southside$motionDistance = -1.0F;

   @Shadow
   protected abstract void setPosition(Vec3 vec);

   @Shadow
   protected abstract void move(float x, float y, float z);

   @Shadow
   public abstract Vec3 getPosition();

   @Shadow
   private float getMaxZoom(float f) {
      throw new AssertionError();
   }

   @Inject(
      method = "setup",
      at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = Shift.AFTER),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(Lnet/minecraft/world/phys/Vec3;)V", shift = Shift.AFTER)
      },
      require = 2
   )
   private void updateMotionCamera(BlockGetter blockView, Entity entity, boolean flag, boolean flag2, float f, CallbackInfo ci) {
      this.southside$motionDistance = -1.0F;
      Minecraft instance = Minecraft.getInstance();
      if (instance.gameRenderer != null && (Object)this == instance.gameRenderer.getMainCamera()) {
         MotionCamera motionCamera = southside$motionCamera();
         if (motionCamera != null && motionCamera.isEnabled()) {
            if (blockView == instance.level && entity instanceof LocalPlayer player && player == instance.player && !player.isSleeping()) {
               Vec3 vec = motionCamera.computePosition(blockView, entity, this.getPosition(), flag);
               this.southside$motionDistance = motionCamera.getCurrentDistance();
               if (flag) {
                  this.setPosition(vec);
               } else if (this.southside$motionDistance > 0.0F) {
                  this.move(-this.getMaxZoom(this.southside$motionDistance), 0.0F, 0.0F);
               }
            } else {
               motionCamera.resetToDefaults();
            }
         }
      }
   }

   @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
   private float applyMotionDistance(float f) {
      return this.southside$motionDistance >= 0.0F ? this.southside$motionDistance : f;
   }

   @Inject(method = "reset", at = @At("RETURN"))
   private void resetMotionCamera(CallbackInfo ci) {
      this.southside$motionDistance = -1.0F;
      Minecraft instance = Minecraft.getInstance();
      if (instance.gameRenderer != null && (Object)this == instance.gameRenderer.getMainCamera()) {
         MotionCamera motionCamera = southside$motionCamera();
         if (motionCamera != null) {
            motionCamera.resetToDefaults();
         }
      }
   }

   @Unique
   private static MotionCamera southside$motionCamera() {
      Southside southside = Southside.INSTANCE;
      return southside != null && southside.getModuleManager() != null ? southside.getModuleManager().getModule(MotionCamera.class) : null;
   }

   @Inject(method = "getMaxZoom(F)F", at = @At("HEAD"), cancellable = true)
   private void onClipToSpaceHead(float f, CallbackInfoReturnable<Float> cir) {
      ViewClip viewClip = Southside.INSTANCE.getModuleManager().getModule(ViewClip.class);
      if (viewClip.isEnabled()) {
         float f2 = f * viewClip.scale.getValue().floatValue();
         cir.setReturnValue(f2);
         cir.cancel();
      }
   }
}
