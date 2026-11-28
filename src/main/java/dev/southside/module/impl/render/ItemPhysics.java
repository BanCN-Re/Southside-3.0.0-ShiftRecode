package dev.southside.module.impl.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.event.EventTarget;
import dev.southside.event.events.RenderStateEvent;
import dev.southside.event.events.TransformationEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.IEntityStateHolder;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;

public class ItemPhysics extends Module {
   @SerializedName("randomRotation")
   public final BooleanValue randomRotation = new BooleanValue("RandomRotation", true);
   @SerializedName("random")
   private final RandomSource random = RandomSource.createNewThreadLocalInstance();
   @SerializedName("cancelVanillaTransform")
   private boolean cancelVanillaTransform;

   public ItemPhysics() {
      super(Category.Render, "ItemPhysics");
   }

   @EventTarget
   public void onTransformation(TransformationEvent transformationEvent) {
      if (this.cancelVanillaTransform) {
         transformationEvent.cancel();
      }
   }

   @EventTarget
   public void onRenderState(RenderStateEvent renderStateEvent) {
      ItemEntityRenderState renderState = renderStateEvent.renderState;
      if (renderState != null && !renderState.item.isEmpty()) {
         ItemStackRenderState itemRenderState = renderState.item;
         PoseStack matrixStack = renderStateEvent.matrixStack;
         boolean flag = !itemRenderState.usesBlockLight();
         boolean cancelVanillaTransform2 = this.cancelVanillaTransform;
         matrixStack.pushPose();

         try {
            this.random.setSeed(renderState.seed);
            float minYOffset = -((float)itemRenderState.getModelBoundingBox().minY);
            matrixStack.translate(0.0F, Math.max(0.0F, minYOffset) + 0.0625F, 0.0F);
            if (renderState instanceof IEntityStateHolder ientitystateholder && ientitystateholder.getEntity() instanceof ItemEntity itemEntity && itemEntity.isInWater()) {
               matrixStack.translate(0.0F, 0.333F, 0.0F);
            }

            matrixStack.translate(0.0F, 0.001F, 0.0F);
            if (flag) {
               matrixStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }

            if ((Boolean)this.randomRotation.getValue()) {
               Axis rotationAxis = flag ? Axis.ZP : Axis.YP;
               matrixStack.mulPose(rotationAxis.rotationDegrees((this.random.nextFloat() * 2.0F - 1.0F) * 90.0F));
            }

            this.cancelVanillaTransform = true;

            for (int i = 0; i < renderState.count; i++) {
               matrixStack.pushPose();

               try {
                  if (i > 0) {
                     float f = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                     float f2 = (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                     matrixStack.translate(f, flag ? f2 : 0.0F, flag ? 0.0F : f2);
                  }

                  itemRenderState.submit(matrixStack, renderStateEvent.submitNodeCollector, renderStateEvent.light, OverlayTexture.NO_OVERLAY, renderState.outlineColor);
               } finally {
                  matrixStack.popPose();
               }

               float f3 = Math.max(this.random.nextFloat() * 0.0625F, 0.03125F);
               matrixStack.translate(0.0F, flag ? 0.0F : f3, flag ? -f3 : 0.0F);
            }
         } finally {
            this.cancelVanillaTransform = cancelVanillaTransform2;
            matrixStack.popPose();
         }

         renderStateEvent.cancel();
      }
   }

   private void render(PoseStack matrices, ItemTransform transformation) {
      ItemTransform adjusted = new ItemTransform(
         transformation.rotation(),
         new org.joml.Vector3f(transformation.translation().x(), 0.0F, transformation.translation().z()),
         transformation.scale(),
         transformation.rightRotation()
      );
      adjusted.apply(false, matrices.last());
   }
}
