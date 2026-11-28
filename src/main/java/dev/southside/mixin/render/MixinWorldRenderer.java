package dev.southside.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.southside.module.impl.render.BrokenClouds;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.server.level.ParticleStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public class MixinWorldRenderer {
   @Final
   @Shadow
   private Minecraft minecraft;
   @Shadow
   private ClientLevel level;
   @Final
   @Shadow
   private CloudRenderer cloudRenderer;
   @Unique
   private boolean southside$brokenClouds;

   @ModifyExpressionValue(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getCloudsType()Lnet/minecraft/client/CloudStatus;")
   )
   private CloudStatus applyBrokenCloudMode(CloudStatus cloudRenderMode) {
      boolean isValidEx = BrokenClouds.isValidEx();
      if (this.southside$brokenClouds != isValidEx) {
         this.southside$brokenClouds = isValidEx;
         this.cloudRenderer.markForRebuild();
      }

      return isValidEx ? CloudStatus.FAST : cloudRenderMode;
   }

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   private ParticleStatus calculateParticleLevel(boolean flag) {
      if (this.minecraft != null && this.level != null) {
         ParticleStatus particlesMode = (ParticleStatus)(Object)this.minecraft.options.particles().get();
         if (flag && particlesMode == ParticleStatus.MINIMAL && this.level.random.nextInt(10) == 0) {
            particlesMode = ParticleStatus.DECREASED;
         }

         if (particlesMode == ParticleStatus.DECREASED && this.level.random.nextInt(3) == 0) {
            particlesMode = ParticleStatus.MINIMAL;
         }

         return particlesMode;
      } else {
         return ParticleStatus.MINIMAL;
      }
   }
}
