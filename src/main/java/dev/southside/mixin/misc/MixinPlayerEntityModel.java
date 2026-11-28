package dev.southside.mixin.misc;

import dev.southside.utils.IslandVisitorEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class MixinPlayerEntityModel {
   @Unique
   private static final float SOUTHSIDE_SEATED_LEAN = -0.16F;
   @Unique
   private static final float SOUTHSIDE_RESTING_ARM_PITCH = 0.28F;
   @Unique
   private static final float SOUTHSIDE_SEATED_LEG_PITCH = -0.7F;
   @Unique
   private static final float SOUTHSIDE_LEAN_SIN = (float)Math.sin(-0.16F);
   @Unique
   private static final float SOUTHSIDE_LEAN_COS = (float)Math.cos(-0.16F);

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
   private void southside$seatMenuVisitor(AvatarRenderState renderState, CallbackInfo ci) {
      if (IslandVisitorEntity.isKeyDown(renderState.id)) {
         PlayerModel playerEntityModel = (PlayerModel)(Object)this;
         southside$leanUpperPart(playerEntityModel.body);
         southside$leanUpperPart(playerEntityModel.head);
         southside$leanUpperPart(playerEntityModel.leftArm);
         southside$leanUpperPart(playerEntityModel.rightArm);
         playerEntityModel.body.xRot = -0.16F;
         playerEntityModel.leftArm.zRot = -0.08F;
         playerEntityModel.rightArm.zRot = 0.08F;
         playerEntityModel.leftArm.xRot = 0.28F;
         playerEntityModel.rightArm.xRot = 0.28F;
         float f = (float)Math.sin((float)(System.currentTimeMillis() % 40000L) * 0.0016F) * 0.035F;
         playerEntityModel.leftLeg.xRot = -0.7F + f;
         playerEntityModel.rightLeg.xRot = -0.7F - f;
         playerEntityModel.leftLeg.yRot = (float) (-Math.PI / 10);
         playerEntityModel.rightLeg.yRot = (float) (Math.PI / 10);
         playerEntityModel.leftLeg.zRot = -0.07853982F;
         playerEntityModel.rightLeg.zRot = 0.07853982F;
      }
   }

   @Unique
   private static void southside$leanUpperPart(ModelPart modelPart) {
      float f = modelPart.y - 12.0F;
      float pivotZ = modelPart.z;
      modelPart.y = 12.0F + f * SOUTHSIDE_LEAN_COS - pivotZ * SOUTHSIDE_LEAN_SIN;
      modelPart.z = f * SOUTHSIDE_LEAN_SIN + pivotZ * SOUTHSIDE_LEAN_COS;
   }
}
