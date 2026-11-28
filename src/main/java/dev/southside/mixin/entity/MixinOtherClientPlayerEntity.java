package dev.southside.mixin.entity;

import com.mojang.authlib.GameProfile;
import dev.southside.utils.IEntityInterpolation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RemotePlayer.class)
public abstract class MixinOtherClientPlayerEntity extends Entity implements IEntityInterpolation {
   @Unique
   private int interpolationTicks;
   @Unique
   private Vec3 interpolatedPosition;
   @Unique
   private Vec3 targetPosition;

   @Override
   public Vec3 getInterpolatedPosition() {
      return this.interpolatedPosition;
   }

   @Override
   public void setTargetPosition(Vec3 vec) {
      this.targetPosition = vec;
   }

   @Unique
   @Override
   public void setInterpolatedPosition(Vec3 vec) {
      this.interpolatedPosition = vec;
   }

   public MixinOtherClientPlayerEntity() {
      super(null, null);
   }

   @Override
   public Vec3 getTargetPosition() {
      return this.targetPosition;
   }

   @Inject(
      method = "aiStep()V",
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/player/RemotePlayer;lerpHeadSteps:I",
         opcode = 180,
         ordinal = 0,
         shift = Shift.BEFORE
      )
   )
   private void interpolateBoundingBox(CallbackInfo ci) {
      if (this.interpolationTicks > 0) {
         double d = 1.0 / this.interpolationTicks;
         double interpolated = Mth.lerp(d, this.interpolatedPosition.x, this.targetPosition.x);
         double interpolated2 = Mth.lerp(d, this.interpolatedPosition.y, this.targetPosition.y);
         double interpolated3 = Mth.lerp(d, this.interpolatedPosition.z, this.targetPosition.z);
         this.interpolatedPosition = new Vec3(interpolated, interpolated2, interpolated3);
         this.setBoundingBox(this.dimensions.makeBoundingBox(this.interpolatedPosition));
         this.interpolationTicks--;
      }
   }

   @Inject(
      method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;Lcom/mojang/authlib/GameProfile;)V",
      at = @At("TAIL")
   )
   private void onInitTail(ClientLevel world, GameProfile gameProfile, CallbackInfo ci) {
      this.interpolatedPosition = this.targetPosition = Vec3.ZERO;
   }

   @Redirect(
      method = "aiStep()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/RemotePlayer;lerpPositionAndRotationStep(IDDDDD)V")
   )
   private void redirectTickMovement(RemotePlayer otherClientPlayerEntity, int n, double d, double d2, double d3, double d4, double d5) {
      double d6 = 1.0 / n;
      double interpolated = Mth.lerp(d6, this.getX(), d);
      double interpolated2 = Mth.lerp(d6, this.getY(), d2);
      double interpolated3 = Mth.lerp(d6, this.getZ(), d3);
      float interpolated4 = (float)Mth.rotLerp(d6, this.getYRot(), d4);
      float interpolated5 = (float)Mth.lerp(d6, this.getXRot(), d5);
      this.setPosRaw(interpolated, interpolated2, interpolated3);
      this.setRot(interpolated4, interpolated5);
   }

   @Override
   public void setInterpolationTicks(int n) {
      this.interpolationTicks = n;
   }

   @Override
   public int getInterpolationTicks() {
      return this.interpolationTicks;
   }
}
