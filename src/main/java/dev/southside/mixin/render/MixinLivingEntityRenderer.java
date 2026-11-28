package dev.southside.mixin.render;

import dev.southside.utils.IMinecraft;
import dev.southside.utils.RotationManager;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>
   extends EntityRenderer<T, S> {
   protected MixinLivingEntityRenderer(Context context) {
      super(context);
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void onUpdateRenderStateTail(T val, S val2, float f, CallbackInfo ci) {
      boolean flag = IMinecraft.mc.player != null && val == IMinecraft.mc.player;
      if (flag) {
         RotationManager.performActionAlt((AvatarRenderState)val2, f);
         RotationManager.performAction((AvatarRenderState)val2, f);
         RotationManager.performActionEx((AvatarRenderState)val2, f);
      }
   }
}
