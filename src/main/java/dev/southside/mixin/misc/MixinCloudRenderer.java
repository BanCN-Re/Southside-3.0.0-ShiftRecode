package dev.southside.mixin.misc;

import com.mojang.blaze3d.vertex.BufferBuilder;
import dev.southside.module.impl.render.BrokenClouds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.CloudRenderer.TextureData;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CloudRenderer.class)
public abstract class MixinCloudRenderer {
   @Shadow
   private TextureData texture;

   @Shadow
   private static int getColor(long l) {
      throw new AssertionError();
   }

   @Inject(method = "buildMesh(Lnet/minecraft/client/renderer/CloudRenderer$RelativeCameraPos;Lcom/mojang/blaze3d/vertex/BufferBuilder;IIIIIIZ)V", at = @At("HEAD"), cancellable = true)
   private void buildBrokenClouds(
      @Coerce Object obj, BufferBuilder bufferBuilder, int n, int n2, int n3, int n4, int n5, int n6, boolean flag, CallbackInfo ci
   ) {
      if (!flag && this.texture != null && BrokenClouds.isValidEx()) {
         float f = 12.0F;
         float f2 = 4.0F * f;
         float farPlaneDistance = Minecraft.getInstance().gameRenderer.getDepthFar();
         int n7 = Math.max(32, Mth.ceil(farPlaneDistance / f));
         float f3 = f2 * Mth.ceil(2.0F * farPlaneDistance / f2);
         f3 = Math.max(f3, n7 * f);
         long[] longArray = this.texture.cells();
         int n8 = this.texture.width();
         int n9 = this.texture.height();

         for (int i = -n7; i <= n7; i++) {
            long l = longArray[Math.floorMod(n2 + i, n9) * n8];
            if (l != 0L) {
               int n10 = ARGB.multiply(n4, getColor(l));
               float f4 = i * f;
               float f5 = f4 + f;

               for (float j = -f3; j < f3; j += f2) {
                  float f6 = Math.min(j + f2, f3);
                  bufferBuilder.addVertex(j, 0.0F, f4).setColor(n10);
                  bufferBuilder.addVertex(j, 0.0F, f5).setColor(n10);
                  bufferBuilder.addVertex(f6, 0.0F, f5).setColor(n10);
                  bufferBuilder.addVertex(f6, 0.0F, f4).setColor(n10);
               }
            }
         }

         ci.cancel();
      }
   }
}
