package dev.southside.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.southside.Southside;
import dev.southside.event.events.PlayerEntityEvent;
import dev.southside.module.impl.combat.KillAura;
import dev.southside.module.impl.movement.KeepSprint;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.utils.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.Rotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Player.class)
public abstract class MixinPlayerEntity extends Entity {
   @Inject(method = "getCurrentItemAttackStrengthDelay()F", at = @At("HEAD"), cancellable = true)
   private void onGetAttackCooldownProgressPerTickHead(CallbackInfoReturnable<Float> cir) {
      if (Southside.INSTANCE.getModuleManager().getModule(OldHitting.class).isEnabled()) {
         cir.setReturnValue(1.0F);
      }
   }

   @ModifyArgs(
      method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V")
   )
   private void preserveAttackVelocity(Args args) {
      if ((Object)this == Minecraft.getInstance().player && KeepSprint.canKeepSprint()) {
         args.set(0, this.getDeltaMovement());
      }
   }

   @ModifyExpressionValue(
      method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F")
   )
   private float modifyAttackYaw(float f) {
      if ((Object)this == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation currentRotation = RotationManager.getCurrentRotation();
         return currentRotation == null ? f : currentRotation.yaw;
      } else {
         return f;
      }
   }

   public MixinPlayerEntity(EntityType<?> entityType, Level world) {
      super(entityType, world);
   }

   @ModifyArgs(
      method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V")
   )
   private void preserveSprintState(Args args) {
      if ((Object)this == Minecraft.getInstance().player && (KeepSprint.canKeepSprint() || KillAura.keepSprint.getValue())) {
         args.set(0, true);
      }
   }

   @Inject(method = "getAttackStrengthScale(F)F", at = @At("HEAD"), cancellable = true)
   private void onGetAttackCooldownProgressHead(float f, CallbackInfoReturnable<Float> cir) {
      if (Southside.INSTANCE.getModuleManager().getModule(OldHitting.class).isEnabled()) {
         cir.setReturnValue(1.0F);
      }
   }

   @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true)
   private void onTickHead(CallbackInfo ci) {
      PlayerEntityEvent playerEntityEvent = new PlayerEntityEvent();
      Southside.INSTANCE.getEventBus().postCancellable(playerEntityEvent);
      if (playerEntityEvent.isCancelled()) {
         ci.cancel();
      }
   }

   @WrapWithCondition(
      method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V", ordinal = 0)
   )
   private boolean shouldSetSprintingAfterAttack(Player player, boolean flag) {
      return (Object)this != Minecraft.getInstance().player || !KeepSprint.canKeepSprint() || flag;
   }

   @WrapWithCondition(
      method = "causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", ordinal = 0)
   )
   private boolean shouldApplyAttackVelocity(Player player, Vec3 vec) {
      return (Object)this != Minecraft.getInstance().player || !KeepSprint.canKeepSprint();
   }
}
