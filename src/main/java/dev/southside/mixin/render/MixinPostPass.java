package dev.southside.mixin.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.southside.utils.IPostPassUniforms;
import java.util.Map;
import net.minecraft.client.renderer.PostPass;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PostPass.class)
public abstract class MixinPostPass implements IPostPassUniforms {
   @Shadow
   @Final
   private String name;

   @Shadow
   @Final
   private Map<String, GpuBuffer> customUniforms;

   @Override
   public void southside$setBlurConfig(float blurDirX, float blurDirY, float radius, float radiusMultiplier, float sampleRate) {
      int size = new Std140SizeCalculator().putVec2().putFloat().putFloat().putFloat().get();
      try (MemoryStack stack = MemoryStack.stackPush()) {
         Std140Builder builder = Std140Builder.onStack(stack, size);
         builder.putVec2(blurDirX, blurDirY);
         builder.putFloat(radius);
         builder.putFloat(radiusMultiplier);
         builder.putFloat(sampleRate);
         GpuBuffer old = this.customUniforms.put(
            "BlurConfig",
            RenderSystem.getDevice().createBuffer(() -> this.name + " / BlurConfig", 128, builder.get())
         );
         if (old != null) {
            old.close();
         }
      }
   }
}
