package dev.southside.mixin.misc;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.southside.utils.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public class MixinItem {
   @ModifyExpressionValue(
      method = "getPlayerPOVHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F")
   )
   private static float modifyRaycastYaw(float f, Level world, Player player, Fluid fluidHandling) {
      if (player == Minecraft.getInstance().player) {
         return RotationManager.getCurrentRotation() != null ? RotationManager.getCurrentRotation().yaw : f;
      } else {
         return f;
      }
   }

   @ModifyExpressionValue(
      method = "getPlayerPOVHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getXRot()F")
   )
   private static float modifyRaycastPitch(float f, Level world, Player player, Fluid fluidHandling) {
      if (player == Minecraft.getInstance().player) {
         return RotationManager.getCurrentRotation() != null ? RotationManager.getCurrentRotation().pitch : f;
      } else {
         return f;
      }
   }
}
