package dev.southside.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.southside.Southside;
import dev.southside.event.events.YawEvent;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.utils.IEntityInterpolation;
import dev.southside.utils.ServerPacketManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.RotationManager;
import dev.southside.utils.Rotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity extends Entity {
   @Unique
   public boolean wasDesyncing = false;
   @Unique
   private VecDeltaCodec trackedPositionSnapshot;
   @Unique
   public int remainingInterpolationTicks = 0;
   @Shadow
   protected double lerpX;
   @Shadow
   protected double lerpY;
   @Shadow
   protected double lerpZ;
   @Shadow
   protected double lerpYRot;
   @Shadow
   protected double lerpXRot;
   @Shadow
   protected int lerpSteps;
   @Unique
   private YawEvent jumpEvent;

   @Inject(method = "lerpTo(DDDFFI)V", at = @At("TAIL"))
   public void onUpdateTrackedPositionAndAnglesTail(double d, double d2, double d3, float f, float f2, int n, CallbackInfo ci) {
      if ((Object)this instanceof RemotePlayer otherClientPlayerEntity) {
         IEntityInterpolation ientityinterpolation = (IEntityInterpolation)otherClientPlayerEntity;
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable)() -> {
                  ientityinterpolation.setTargetPosition(new Vec3(d, d2, d3));
                  ientityinterpolation.setInterpolationTicks(n);
               });
            }
         } else {
            ientityinterpolation.setTargetPosition(new Vec3(d, d2, d3));
            ientityinterpolation.setInterpolationTicks(n);
         }
      }
   }

   @Inject(method = "getCurrentSwingDuration()I", at = @At("RETURN"), cancellable = true)
   private void onGetHandSwingDurationReturn(CallbackInfoReturnable<Integer> cir) {
      if ((Object)this == Minecraft.getInstance().player) {
         OldHitting oldHitting = Southside.INSTANCE.getModuleManager().getModule(OldHitting.class);
         if (oldHitting.isEnabled()) {
            double currentValue = oldHitting.speed.getCurrentValue();
            if (currentValue != 0.0) {
               cir.setReturnValue((int)Math.max(1.0, ((Integer)cir.getReturnValue()).intValue() / Math.abs(currentValue)));
            }
         }
      }
   }

   @Inject(method = "jumpFromGround()V", at = @At("HEAD"))
   private void onJumpHead(CallbackInfo ci) {
      if (Minecraft.getInstance().player != null && (LivingEntity)(Object)this == Minecraft.getInstance().player) {
         this.jumpEvent = new YawEvent(this.getYRot());
         Southside.INSTANCE.getEventBus().postEvent(this.jumpEvent);
      }
   }

   @ModifyExpressionValue(
      method = "jumpFromGround()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F")
   )
   private float modifyJumpYaw(float f) {
      return this.jumpEvent == null ? f : this.jumpEvent.getYaw();
   }

   @ModifyExpressionValue(
      method = "updateFallFlyingMovement(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getXRot()F")
   )
   private float modifyGlidingPitch(float f) {
      if ((Object)this == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation currentRotation = RotationManager.getCurrentRotation();
         return currentRotation == null ? f : currentRotation.pitch;
      } else {
         return f;
      }
   }

   @Inject(method = "cancelLerp()V", at = @At("HEAD"))
   private void onResetLerpHead(CallbackInfo ci) {
      if ((Object)this instanceof RemotePlayer otherClientPlayerEntity) {
         IEntityInterpolation ientityinterpolation = (IEntityInterpolation)otherClientPlayerEntity;
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable)() -> ientityinterpolation.setInterpolationTicks(0));
            }
         } else {
            ientityinterpolation.setInterpolationTicks(0);
         }
      }
   }

   public MixinLivingEntity() {
      super(null, null);
   }

   @Inject(method = "aiStep()V", at = @At("HEAD"))
   public void onTickMovementHead(CallbackInfo ci) {
      if (this.trackedPositionSnapshot == null) {
         this.trackedPositionSnapshot = new VecDeltaCodec();
      }

      this.trackedPositionSnapshot.setBase(this.getPositionCodec().getBase());
      if (ServerPacketManager.active && !this.wasDesyncing) {
         this.remainingInterpolationTicks = this.lerpSteps;
      }

      if (ServerPacketManager.active && this.remainingInterpolationTicks > 0) {
         this.remainingInterpolationTicks--;
      }

      this.wasDesyncing = ServerPacketManager.active;
   }

   @ModifyExpressionValue(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F"),
      slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F", ordinal = 1))
   )
   private float modifyTickYaw(float f) {
      if ((Object)this != Minecraft.getInstance().player) {
         return f;
      }

      Rotation currentRotation = RotationManager.getCurrentRotation();
      return currentRotation == null ? f : currentRotation.yaw;
   }

   @Shadow
   public abstract float getViewYRot(float f);

   @ModifyExpressionValue(
      method = "tickHeadTurn(FF)F",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F")
   )
   private float modifyHeadYaw(float f) {
      if ((Object)this != Minecraft.getInstance().player) {
         return f;
      }

      Rotation currentRotation = RotationManager.getCurrentRotation();
      return currentRotation == null ? f : currentRotation.yaw;
   }

   @ModifyExpressionValue(
      method = "updateFallFlyingMovement(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;")
   )
   private Vec3 modifyGlidingDirection(Vec3 vec) {
      if ((Object)this == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation currentRotation = RotationManager.getCurrentRotation();
         if (currentRotation == null) {
            return vec;
         }

         float f = Mth.cos(-currentRotation.yaw * (float) (Math.PI / 180.0));
         float f2 = Mth.sin(-currentRotation.yaw * (float) (Math.PI / 180.0));
         float f3 = Mth.cos(currentRotation.pitch * (float) (Math.PI / 180.0));
         float f4 = Mth.sin(currentRotation.pitch * (float) (Math.PI / 180.0));
         return new Vec3(f2 * f3, -f4, f * f3);
      } else {
         return vec;
      }
   }
}
