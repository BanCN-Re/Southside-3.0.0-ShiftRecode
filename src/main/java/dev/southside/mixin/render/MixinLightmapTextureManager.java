package dev.southside.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.southside.Southside;
import dev.southside.module.impl.render.FullBright;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public abstract class MixinLightmapTextureManager {
   @ModifyExpressionValue(
      method = "updateLightTexture(F)V",
      at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1)
   )
   private float modifyUpdate(float original) {
      FullBright fullBright = Southside.INSTANCE.getModuleManager().getModule(FullBright.class);
      return fullBright != null && fullBright.isEnabled() ? 114514.0F : original;
   }
}
