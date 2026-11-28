package dev.southside.module.impl.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.event.EventTarget;
import dev.southside.event.events.RenderStateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.NumberValue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

public class Item2D extends Module {
   @SerializedName("scale")
   public final NumberValue scale = new NumberValue("Scale", 1.0F, 0.3F, 3.0F, 0.1F);
   @SerializedName("bobbing")
   public final BooleanValue bobbing = new BooleanValue("Bobbing", true);

   public Item2D() {
      super(Category.Render, "Item2D", "Render dropped items as flat 2D sprites facing the camera");
   }

   @EventTarget
   public void onRenderState(RenderStateEvent renderStateEvent) {
      ItemEntityRenderState renderState = renderStateEvent.renderState;
      if (renderState != null && !renderState.item.isEmpty()) {
         ItemStackRenderState itemRenderState = renderState.item;
         PoseStack matrixStack = renderStateEvent.matrixStack;
         Camera camera = mc2.gameRenderer.getMainCamera();
         matrixStack.pushPose();

         try {
            float f = this.bobbing.getValue() ? Mth.sin(renderState.ageInTicks / 10.0F + renderState.bobOffset) * 0.1F + 0.1F : 0.05F;
            float minYOffset = -((float)itemRenderState.getModelBoundingBox().minY) + 0.0625F;
            matrixStack.translate(0.0F, f + minYOffset, 0.0F);
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0F - camera.yRot()));
            matrixStack.mulPose(Axis.XP.rotationDegrees(-camera.xRot()));
            float f2 = ((Number)this.scale.getValue()).floatValue();
            matrixStack.scale(f2, f2, 0.01F);
            itemRenderState.submit(matrixStack, renderStateEvent.submitNodeCollector, renderStateEvent.light, OverlayTexture.NO_OVERLAY, renderState.outlineColor);
         } finally {
            matrixStack.popPose();
         }

         renderStateEvent.cancel();
      }
   }
}
