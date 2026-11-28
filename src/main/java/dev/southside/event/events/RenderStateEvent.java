package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.utils.CancellableEvent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;

public class RenderStateEvent extends CancellableEvent {
   private static final RenderStateEvent INSTANCE = new RenderStateEvent();
   @SerializedName("renderState")
   public ItemEntityRenderState renderState;
   @SerializedName("matrixStack")
   public PoseStack matrixStack;
   @SerializedName("vertexConsumerProvider")
   public MultiBufferSource vertexConsumerProvider;
   @SerializedName("light")
   public int light;

   public static RenderStateEvent getRenderStateEvent(ItemEntityRenderState itemEntityRenderState, PoseStack matrices, MultiBufferSource vertexConsumers, int n) {
      INSTANCE.setCancelled(false);
      INSTANCE.renderState = itemEntityRenderState;
      INSTANCE.matrixStack = matrices;
      INSTANCE.vertexConsumerProvider = vertexConsumers;
      INSTANCE.light = n;
      return INSTANCE;
   }
}
