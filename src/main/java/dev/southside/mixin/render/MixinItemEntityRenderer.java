package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.event.events.RenderStateEvent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class MixinItemEntityRenderer {
   @Inject(
      method = "render(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderHead(ItemEntityRenderState itemEntityRenderState, PoseStack matrices, MultiBufferSource vertexConsumers, int n, CallbackInfo ci) {
      RenderStateEvent renderStateEvent = (RenderStateEvent)Southside.INSTANCE.getEventBus().postCancellableEvent(RenderStateEvent.getRenderStateEvent(itemEntityRenderState, matrices, vertexConsumers, n));
      if (renderStateEvent.isCancelled()) {
         ci.cancel();
      }
   }
}
