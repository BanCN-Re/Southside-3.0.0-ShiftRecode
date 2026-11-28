package dev.southside.event.events;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;

public class CameraEvent {
   @SerializedName("camera")
   public Camera camera;
   @SerializedName("matrixStack")
   public PoseStack matrixStack;
   @SerializedName("tickDelta")
   public float tickDelta;

   public Camera getCamera() {
      return this.camera;
   }

   public Matrix4f getMatrix4f() {
      return this.matrixStack.last().pose();
   }

   public CameraEvent(Camera camera2, PoseStack matrices, float f) {
      this.tickDelta = f;
      this.camera = camera2;
      this.matrixStack = matrices;
   }

   public PoseStack getMatrixStack() {
      return this.matrixStack;
   }
}
