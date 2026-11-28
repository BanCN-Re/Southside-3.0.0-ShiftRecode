package dev.southside.mixin.render;

import dev.southside.Southside;
import dev.southside.module.impl.render.NoRender;
import net.minecraft.client.particle.FireworkParticles.OverlayParticle;
import net.minecraft.client.particle.FireworkParticles.Starter;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public class MixinParticleManager {
   @Inject(
      at = @At("HEAD"),
      method = "add(Lnet/minecraft/client/particle/Particle;)V",
      cancellable = true
   )
   public void onAddParticleHead(Particle particle, CallbackInfo ci) {
      NoRender noRender = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      if (noRender.isEnabled()) {
         if (noRender.explosions.getValue() && particle instanceof HugeExplosionParticle) {
            ci.cancel();
         }

         if (noRender.breakParticles.getValue() && particle instanceof TerrainParticle) {
            ci.cancel();
         }

         if (noRender.flowerRocket.getValue() && (particle instanceof Starter || particle instanceof OverlayParticle)) {
            ci.cancel();
         }
      }
   }
}
