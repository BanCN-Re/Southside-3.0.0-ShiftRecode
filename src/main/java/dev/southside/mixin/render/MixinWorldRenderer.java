package dev.southside.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.southside.module.impl.render.BrokenClouds;
import dev.southside.utils.WorldRendererAccessor;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public class MixinWorldRenderer implements WorldRendererAccessor {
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
   @Unique
   private Frustum southside$cullingFrustum;

   @Override
   public Frustum getFrustum() {
      return this.southside$cullingFrustum;
   }

   @Inject(method = "prepareCullFrustum", at = @At("RETURN"))
   private void captureCullFrustum(Matrix4f frustumMatrix, Matrix4f projectionMatrix, Vec3 cameraPosition, CallbackInfoReturnable<Frustum> cir) {
      this.southside$cullingFrustum = cir.getReturnValue();
   }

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
}
