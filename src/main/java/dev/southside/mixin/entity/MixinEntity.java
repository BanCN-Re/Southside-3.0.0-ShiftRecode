package dev.southside.mixin.entity;

import dev.southside.Southside;
import dev.southside.module.impl.render.Glow;
import dev.southside.utils.IEntityInterpolation;
import dev.southside.utils.ServerPacketManager;
import java.util.Optional;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class MixinEntity {
   @Inject(method = "moveOrInterpolateTo(Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;)V", at = @At("TAIL"))
   private void onMoveOrInterpolateToTail(Optional<Vec3> pos, Optional<Float> yRot, Optional<Float> xRot, CallbackInfo ci) {
      if ((Object)this instanceof RemotePlayer otherClientPlayerEntity && pos.isPresent()) {
         IEntityInterpolation ientityinterpolation = (IEntityInterpolation)otherClientPlayerEntity;
         Vec3 target = pos.get();
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable)() -> {
                  ientityinterpolation.setTargetPosition(target);
                  ientityinterpolation.setInterpolationTicks(3);
               });
            }
         } else {
            ientityinterpolation.setTargetPosition(target);
            ientityinterpolation.setInterpolationTicks(3);
         }
      }
   }

   @Inject(method = "snapTo(DDDFF)V", at = @At("HEAD"))
   private void onSnapToHead(double x, double y, double z, float yRot, float xRot, CallbackInfo ci) {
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

   @Inject(method = "isCurrentlyGlowing()Z", at = @At("HEAD"), cancellable = true)
   private void applyGlow(CallbackInfoReturnable<Boolean> cir) {
      Entity entity = (Entity)(Object)this;
      Glow glowModule = this.getGlowModule();
      if (glowModule != null && glowModule.isValidTarget(entity)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "getTeamColor()I", at = @At("HEAD"), cancellable = true)
   private void applyGlowColor(CallbackInfoReturnable<Integer> cir) {
      Entity entity = (Entity)(Object)this;
      Glow glowModule = this.getGlowModule();
      if (glowModule != null && glowModule.isValidTarget(entity)) {
         cir.setReturnValue(glowModule.computeInt(entity));
      }
   }

   @Unique
   private Glow getGlowModule() {
      try {
         return Southside.INSTANCE
            .getModuleManager()
            .getModules()
            .stream()
            .filter(module -> module.getClass() == Glow.class)
            .map(Glow.class::cast)
            .findFirst()
            .orElse(null);
      } catch (Exception e) {
         return null;
      }
   }
}
