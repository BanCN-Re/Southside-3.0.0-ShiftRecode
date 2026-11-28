package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.utils.CancellableEvent;
import net.minecraft.client.renderer.block.model.ItemTransform;

public class TransformationEvent extends CancellableEvent {
   public static TransformationEvent INSTANCE = new TransformationEvent();
   @SerializedName("transformation")
   public ItemTransform transformation;
   @SerializedName("leftHanded")
   public boolean leftHanded;
   @SerializedName("matrixStack")
   public PoseStack matrixStack;

   public static TransformationEvent getTransformationEvent(ItemTransform transformation2, boolean flag, PoseStack matrices) {
      INSTANCE.setCancelled(false);
      INSTANCE.transformation = transformation2;
      INSTANCE.leftHanded = flag;
      INSTANCE.matrixStack = matrices;
      return INSTANCE;
   }
}
