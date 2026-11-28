package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.module.impl.render.RainLove;
import dev.southside.utils.IslandVisitorEntity;
import dev.southside.utils.WingsFeatureRenderer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class MixinPlayerEntityRenderer {
   @Inject(
      method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("RETURN")
   )
   private void animatePlayerScale(AvatarRenderState renderState, PoseStack matrices, CallbackInfo ci) {
      Southside southside = Southside.INSTANCE;
      if (southside != null && southside.getModuleManager() != null) {
         RainLove rainLove = southside.getModuleManager().getModule(RainLove.class);
         if (rainLove.isEnabled()) {
            rainLove.render(renderState, matrices);
         }
      }
   }

   @Inject(
      method = "<init>(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;Z)V",
      at = @At("RETURN")
   )
   private void onInitReturn(Context context, boolean flag, CallbackInfo ci) {
      AvatarRenderer playerEntityRenderer = (AvatarRenderer)(Object)this;
      playerEntityRenderer.addLayer(new WingsFeatureRenderer((RenderLayerParent<AvatarRenderState, PlayerModel>)this));
   }

   @Inject(
      method = "renderNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/network/chat/Component;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderLabel(AvatarRenderState renderState, Component text, PoseStack matrices, MultiBufferSource vertexConsumers, int n, CallbackInfo ci) {
      if (IslandVisitorEntity.isKeyDown(renderState.id)) {
         ci.cancel();
      }
   }
}
