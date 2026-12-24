package dev.southside.event.events;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.utils.CancellableEvent;
import net.minecraft.client.resources.model.cuboid.ItemTransform;

public class TransformationEvent extends CancellableEvent {
   public static TransformationEvent INSTANCE = new TransformationEvent();
   public ItemTransform transformation;
   public boolean leftHanded;
   public PoseStack matrixStack;

   public static TransformationEvent getTransformationEvent(ItemTransform transformation2, boolean flag, PoseStack matrices) {
      INSTANCE.setCancelled(false);
      INSTANCE.transformation = transformation2;
      INSTANCE.leftHanded = flag;
      INSTANCE.matrixStack = matrices;
      return INSTANCE;
   }
}
