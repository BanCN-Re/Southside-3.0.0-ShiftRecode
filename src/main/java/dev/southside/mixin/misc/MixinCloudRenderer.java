package dev.southside.mixin.misc;

import dev.southside.module.impl.render.BrokenClouds;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.CloudRenderer.TextureData;
import net.minecraft.core.Direction;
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
   protected abstract void encodeFace(ByteBuffer buffer, int cellX, int cellZ, Direction face, int offset);

   @Inject(method = "buildMesh(Lnet/minecraft/client/renderer/CloudRenderer$RelativeCameraPos;Ljava/nio/ByteBuffer;IIZI)V", at = @At("HEAD"), cancellable = true)
   private void buildBrokenClouds(
      @Coerce Object obj, ByteBuffer buffer, int cellX, int cellZ, boolean fancyClouds, int size, CallbackInfo ci
   ) {
      if (!fancyClouds && this.texture != null && BrokenClouds.isValidEx()) {
         long[] cells = this.texture.cells();
         int width = this.texture.width();
         int height = this.texture.height();

         for (int z = -size; z <= size; z++) {
            long cell = cells[Math.floorMod(cellZ + z, height) * width];
            if (cell != 0L) {
               for (int x = -size; x <= size; x++) {
                  if (x * x + z * z <= size * size) {
                     this.encodeFace(buffer, x, z, Direction.DOWN, 32);
                  }
               }
            }
         }

         ci.cancel();
      }
   }
}
