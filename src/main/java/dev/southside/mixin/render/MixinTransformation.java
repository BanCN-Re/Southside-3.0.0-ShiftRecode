package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.event.events.TransformationEvent;
import net.minecraft.client.renderer.block.model.ItemTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemTransform.class)
public abstract class MixinTransformation {
   @Inject(
      method = "apply(ZLcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onApplyHead(boolean flag, PoseStack matrices, CallbackInfo ci) {
      TransformationEvent transformationEvent = (TransformationEvent)Southside.INSTANCE
         .getEventBus()
         .postCancellableEvent(TransformationEvent.getTransformationEvent((ItemTransform)(Object)this, flag, matrices));
      if (transformationEvent.isCancelled()) {
         ci.cancel();
      }
   }
}
