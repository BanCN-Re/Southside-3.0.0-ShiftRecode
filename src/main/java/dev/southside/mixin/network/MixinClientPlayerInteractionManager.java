package dev.southside.mixin.network;

import dev.southside.Southside;
import dev.southside.event.Stage;
import dev.southside.event.events.EntityEvent;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.utils.InteractionStateFlags;
import dev.southside.utils.IslandVisitorEntity;
import dev.southside.utils.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import dev.southside.utils.Rotation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MixinClientPlayerInteractionManager {
   @Unique
   private float savedYaw;
   @Unique
   private float savedPitch;
   @Shadow
   @Final
   public Minecraft minecraft;

   @Unique
   private void applyInteractionRotation(Player player) {
      if (this.minecraft.player != null) {
         this.savedYaw = player.getYRot();
         this.savedPitch = player.getXRot();
         Rotation activeRotation = RotationManager.getActiveRotation();
         player.setYRot(Disabler.normalizeYawDiff(activeRotation.yaw, RotationManager.getServerRotation().yaw));
         Rotation activeRotation2 = RotationManager.getActiveRotation();
         player.setXRot(activeRotation2.pitch);
         Disabler.postDelayPackets(true);
      }
   }

   @Unique
   private void restorePlayerRotation(Player player) {
      if (this.minecraft.player != null) {
         player.setYRot(this.savedYaw);
         player.setXRot(this.savedPitch);
         Disabler.postDelayPackets(false);
      }
   }

   @Inject(
      method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onAttackEntityHead(Player player, Entity entity, CallbackInfo ci) {
      EntityEvent entityEvent = new EntityEvent(entity, Stage.PRE);
      Southside.INSTANCE.getEventBus().postCancellable(entityEvent);
      if (entityEvent.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "ensureHasSentCarriedItem()V", at = @At("HEAD"), cancellable = true)
   private void onSyncSelectedSlotHead(CallbackInfo ci) {
      if (InteractionStateFlags.active) {
         ci.cancel();
      }
   }

   @Inject(
      method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
      at = @At("TAIL")
   )
   private void onAttackEntityTail(Player player, Entity entity, CallbackInfo ci) {
      EntityEvent entityEvent = new EntityEvent(entity, Stage.POST);
      Southside.INSTANCE.getEventBus().postCancellable(entityEvent);
   }

   @Inject(
      method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
      at = @At("HEAD")
   )
   private void onInteractItemHead(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (Minecraft.getInstance().player == player) {
         this.applyInteractionRotation(player);
      }
   }

   @Inject(
      method = "interactAt(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onInteractEntityAtLocationHead(Player player, Entity entity, EntityHitResult entityHit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (hand == InteractionHand.MAIN_HAND && entity instanceof IslandVisitorEntity islandVisitorEntity) {
         if (player.isShiftKeyDown()) {
            IslandVisitorEntity.performAction(islandVisitorEntity, player);
            cir.setReturnValue(InteractionResult.SUCCESS);
            cir.cancel();
         }
      }
   }

   @Inject(
      method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
      at = @At("HEAD")
   )
   private void onInteractBlockHead(LocalPlayer player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
      if (Minecraft.getInstance().player == player) {
         this.applyInteractionRotation(player);
      }
   }

   @Inject(
      method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
      at = @At("RETURN")
   )
   private void onInteractBlockReturn(LocalPlayer player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
      if (Minecraft.getInstance().player == player) {
         this.restorePlayerRotation(player);
      }
   }

   @Inject(
      method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
      at = @At("RETURN")
   )
   private void onInteractItemReturn(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (Minecraft.getInstance().player == player) {
         this.restorePlayerRotation(player);
      }
   }
}
