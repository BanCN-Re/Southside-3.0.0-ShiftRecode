package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.joml.Matrix4f;

public class RenderDrawBuffer {
   @SerializedName("vertexConsumers")
   public final BufferSource vertexConsumers;
   @SerializedName("matrix")
   public Matrix4f matrix = new Matrix4f().identity();

   public Matrix4f getMatrix() {
      return this.matrix;
   }

   public RenderDrawBuffer getRenderDrawBuffer(PoseStack matrices) {
      return this.getRenderDrawBuffer(matrices.last().pose());
   }

   public RenderDrawBuffer getRenderDrawBuffer(Matrix4f matrix2) {
      this.matrix = matrix2;
      return this;
   }

   public RenderDrawBuffer(int n) {
      ByteBufferBuilder bufferAllocator = new ByteBufferBuilder(n);
      this.vertexConsumers = MultiBufferSource.immediate(bufferAllocator);
   }

   public BufferSource getVertexConsumers() {
      return this.vertexConsumers;
   }
}
