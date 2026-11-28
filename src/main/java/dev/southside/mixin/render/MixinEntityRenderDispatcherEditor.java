package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.module.impl.world.EntityEditor;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.DonkeyRenderState;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PigRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class MixinEntityRenderDispatcherEditor {
   @Shadow
   private Map<EntityType<?>, EntityRenderer<?, ?>> renderers;
   @Shadow
   public Camera camera;

   @Unique
   private LivingEntityRenderState createReplacementRenderState() {
      int n = EntityEditor.computeInt();

      return (LivingEntityRenderState)(switch (n) {
         case 1 -> new SheepRenderState();
         case 2 -> new WolfRenderState();
         case 3 -> new CamelRenderState();
         case 4 -> new DonkeyRenderState();
         case 5 -> new CreeperRenderState();
         case 6 -> new SkeletonRenderState();
         case 7 -> new ZombieRenderState();
         case 8 -> new LivingEntityRenderState();
         case 9 -> new IronGolemRenderState();
         default -> new PigRenderState();
      });
   }

   @Shadow
   public abstract <T extends Entity> EntityRenderer<? super T, ?> getRenderer(T val);

   @Unique
   private void renderReplacementEntity(
      Entity entity, double d, double d2, double d3, float f, PoseStack matrices, MultiBufferSource vertexConsumers, int n, EntityRenderer entityRenderer
   ) {
      LivingEntityRenderState livingEntityRenderState = this.createReplacementRenderState();
      livingEntityRenderState.x = Mth.lerp(f, entity.xOld, entity.getX());
      livingEntityRenderState.y = Mth.lerp(f, entity.yOld, entity.getY());
      livingEntityRenderState.z = Mth.lerp(f, entity.zOld, entity.getZ());
      livingEntityRenderState.isInvisible = entity.isInvisible();
      livingEntityRenderState.ageInTicks = entity.tickCount + f;
      livingEntityRenderState.boundingBoxWidth = entity.getBbWidth();
      livingEntityRenderState.boundingBoxHeight = entity.getBbHeight();
      livingEntityRenderState.eyeHeight = entity.getEyeHeight();
      livingEntityRenderState.distanceToCameraSq = entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
      livingEntityRenderState.isDiscrete = entity.isDiscrete();
      livingEntityRenderState.displayFireAnimation = entity.displayFireAnimation();
      if (entity instanceof LivingEntity living) {
         livingEntityRenderState.bodyRot = Mth.rotLerp(f, living.yBodyRotO, living.yBodyRot);
         livingEntityRenderState.yRot = Mth.rotLerp(f, living.yRotO, living.getYRot());
         livingEntityRenderState.xRot = Mth.lerp(f, living.xRotO, living.getXRot());
         livingEntityRenderState.scale = living.getScale();
         livingEntityRenderState.ageScale = 1.0F;
         livingEntityRenderState.isBaby = living.isBaby();
         livingEntityRenderState.hasRedOverlay = living.hurtTime > 0;
         livingEntityRenderState.deathTime = living.deathTime;
         livingEntityRenderState.walkAnimationPos = living.walkAnimation.speed(f);
         livingEntityRenderState.walkAnimationSpeed = living.walkAnimation.position(f);
         livingEntityRenderState.isInWater = living.isInWater();
      } else {
         livingEntityRenderState.bodyRot = Mth.rotLerp(f, entity.yRotO, entity.getYRot());
         livingEntityRenderState.yRot = livingEntityRenderState.bodyRot;
         livingEntityRenderState.xRot = Mth.lerp(f, entity.xRotO, entity.getXRot());
         livingEntityRenderState.scale = 1.0F;
         livingEntityRenderState.ageScale = 1.0F;
      }

      if (entity instanceof Player player) {
         String text = player.getGameProfile() != null ? player.getGameProfile().name() : player.getDisplayName().getString();
         livingEntityRenderState.nameTag = Component.literal(text);
      } else {
         livingEntityRenderState.nameTag = entity.getType().getDescription();
      }

      Vec3 pointNullable = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(f));
      livingEntityRenderState.nameTagAttachment = pointNullable;
      matrices.pushPose();

      try {
         Vec3 positionOffset = entityRenderer.getRenderOffset(livingEntityRenderState);
         double d4 = d + positionOffset.x();
         double d5 = d2 + positionOffset.y();
         double d6 = d3 + positionOffset.z();
         matrices.translate(d4, d5, d6);
         entityRenderer.render(livingEntityRenderState, matrices, vertexConsumers, n);
         matrices.translate(-positionOffset.x(), -positionOffset.y(), -positionOffset.z());
      } finally {
         matrices.popPose();
      }
   }

   @Inject(
      method = "render(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private <E extends Entity> void onRenderHead(
      E val, double d, double d2, double d3, float f, PoseStack matrices, MultiBufferSource vertexConsumers, int n, CallbackInfo ci
   ) {
      if (EntityEditor.shouldReplace(val)) {
         EntityType entityType = EntityEditor.getEntityType();
         EntityRenderer entityRenderer = this.renderers.get(entityType);
         if (entityRenderer != null) {
            try {
               this.renderReplacementEntity(val, d, d2, d3, f, matrices, vertexConsumers, n, entityRenderer);
               ci.cancel();
            } catch (Exception e) {
            }
         }
      }
   }
}
