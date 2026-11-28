package dev.southside.mixin.render;

import dev.southside.utils.IBakedQuadVertices;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BakedQuad.class)
public abstract class MixinBakedQuad implements IBakedQuadVertices {
   @Shadow
   public abstract Vector3fc position(int index);

   @Override
   public float vertexY(int n) {
      return this.position(n).y();
   }

   @Override
   public float vertexX(int n) {
      return this.position(n).x();
   }

   @Override
   public float vertexZ(int n) {
      return this.position(n).z();
   }
}
