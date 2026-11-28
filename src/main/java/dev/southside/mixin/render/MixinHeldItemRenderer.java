package dev.southside.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.Southside;
import dev.southside.event.events.HandEvent;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.utils.HeldItemAnimationGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.tags.ItemTags;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class MixinHeldItemRenderer {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   private ItemStack offHandItem;

   @Shadow
   public abstract void renderItem(
      LivingEntity living, ItemStack stack, ItemDisplayContext modelTransformationMode, PoseStack matrices, SubmitNodeCollector nodeCollector, int n
   );

   @Inject(
      method = "renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderFirstPersonItemHead(
      AbstractClientPlayer player,
      float f,
      float f2,
      InteractionHand hand,
      float f3,
      ItemStack stack,
      float f4,
      PoseStack matrices,
      SubmitNodeCollector nodeCollector,
      int n,
      CallbackInfo ci
   ) {
      if (!player.isScoping()) {
         OldHitting oldHitting = Southside.INSTANCE.getModuleManager().getModule(OldHitting.class);
         boolean flag = hand == InteractionHand.MAIN_HAND;
         HumanoidArm arm = flag ? player.getMainArm() : player.getMainArm().getOpposite();
         boolean flag2 = arm == HumanoidArm.RIGHT;
         int n2 = flag2 ? 1 : -1;
         matrices.pushPose();
         if (stack.isEmpty()) {
            if (flag && !player.isInvisible()) {
               this.renderPlayerArm(matrices, nodeCollector, n, f4, f3, arm);
            }
         } else if (stack.has(DataComponents.MAP_ID)) {
            if (flag && this.offHandItem.isEmpty()) {
               this.renderTwoHandedMap(matrices, nodeCollector, n, f2, f4, f3);
            } else {
               this.renderOneHandedMap(matrices, nodeCollector, n, f4, arm, f3, stack);
            }
         } else {
            if (stack.is(Items.CROSSBOW)) {
               this.applyCrossbowTransform(player, hand, stack, f, f3, f4, matrices, arm);
            } else if (this.shouldRenderLegacyBlocking(player, flag, stack, oldHitting)) {
               oldHitting.render(matrices, n2, f4, f3, arm);
            } else {
               if (oldHitting.isEnabled() && flag) {
                  matrices.translate(oldHitting.mouseXOffset.getCurrentValue(), oldHitting.mouseYOffset.getCurrentValue(), oldHitting.mouseZOffset.getCurrentValue());
               }

               if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
                  this.applyItemUseTransform(player, stack, arm, f, f3, f4, matrices, oldHitting);
               } else if (player.isAutoSpinAttack()) {
                  this.applyItemArmTransform(matrices, arm, f4);
                  matrices.translate(n2 * -0.4F, 0.8F, 0.3F);
                  matrices.mulPose(Axis.YP.rotationDegrees(n2 * 65.0F));
                  matrices.mulPose(Axis.ZP.rotationDegrees(n2 * -85.0F));
               } else {
                  this.applyItemArmTransform(matrices, arm, f4);
                  this.swingArm(f3, matrices, n2, arm);
               }
            }

            ItemDisplayContext modelTransformationMode = flag2 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            this.renderItem(player, stack, modelTransformationMode, matrices, nodeCollector, n);
         }

         matrices.popPose();
         ci.cancel();
      }
   }

   @Unique
   private boolean hasOffHandProjectileOrPotion(AbstractClientPlayer player) {
      ItemStack offHandStack = player.getOffhandItem();
      return !offHandStack.isEmpty()
         && (
            offHandStack.getItem() instanceof SnowballItem
               || offHandStack.getItem() instanceof EggItem
               || offHandStack.getItem() instanceof EnderpearlItem
               || offHandStack.getItem() instanceof ExperienceBottleItem
               || offHandStack.getItem() instanceof PotionItem
               || offHandStack.getItem() instanceof LingeringPotionItem
               || offHandStack.getItem() instanceof SplashPotionItem
         );
   }

   @Unique
   private boolean shouldRenderLegacyBlocking(AbstractClientPlayer player, boolean flag, ItemStack stack, OldHitting oldHitting) {
      boolean hasOffHandProjectileOrPotion = this.hasOffHandProjectileOrPotion(player);
      boolean flag2 = player.getMainHandItem().getUseAnimation() == ItemUseAnimation.EAT || player.getMainHandItem().getUseAnimation() == ItemUseAnimation.DRINK;
      boolean flag3 = player.getOffhandItem().getUseAnimation() == ItemUseAnimation.EAT || player.getOffhandItem().getUseAnimation() == ItemUseAnimation.DRINK;
      boolean flag4 = false;
      if (flag) {
         flag4 = HeldItemAnimationGuard.isValid()
            || this.minecraft.options.keyUse.isDown()
               && player.containerMenu == player.inventoryMenu
               && !hasOffHandProjectileOrPotion
               && (!flag2 || player.getUsedItemHand() != InteractionHand.MAIN_HAND)
               && (!flag3 || player.getUsedItemHand() != InteractionHand.OFF_HAND);
      }

      boolean flag5 = stack.is(ItemTags.SWORDS);
      if (oldHitting.axeItemTransform.getValue()) {
         flag5 = stack.is(ItemTags.SWORDS) || stack.getItem() instanceof AxeItem;
      }

      return oldHitting.isEnabled() && flag5 && flag4;
   }

   @Unique
   private void applyCrossbowTransform(
      AbstractClientPlayer player, InteractionHand hand, ItemStack stack, float f, float f2, float f3, PoseStack matrices, HumanoidArm arm
   ) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      boolean isCharged = CrossbowItem.isCharged(stack);
      if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
         this.applyItemArmTransform(matrices, arm, f3);
         matrices.translate(n * -0.4785682F, -0.094387F, 0.05731531F);
         matrices.mulPose(Axis.XP.rotationDegrees(-11.935F));
         matrices.mulPose(Axis.YP.rotationDegrees(n * 65.3F));
         matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
         float f4 = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
         float f5 = f4 / CrossbowItem.getChargeDuration(stack, player);
         if (f5 > 1.0F) {
            f5 = 1.0F;
         }

         this.applyChargeShake(matrices, f4, f5);
         matrices.translate(f5 * 0.0F, f5 * 0.0F, f5 * 0.04F);
         matrices.scale(1.0F, 1.0F, 1.0F + f5 * 0.2F);
         matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
      } else {
         this.applyItemArmTransform(matrices, arm, f3);
         this.swingArm(f2, matrices, n, arm);
         if (isCharged && f2 < 0.001F && hand == InteractionHand.MAIN_HAND) {
            matrices.translate(n * -0.641864F, 0.0F, 0.0F);
            matrices.mulPose(Axis.YP.rotationDegrees(n * 10.0F));
         }
      }
   }

   @Unique
   private void applyItemUseTransform(
      AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float f, float f2, float f3, PoseStack matrices, OldHitting oldHitting
   ) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      ItemUseAnimation useAction = stack.getUseAnimation();
      if (useAction == ItemUseAnimation.NONE) {
         this.applyItemArmTransform(matrices, arm, f3);
      } else if (useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK) {
         this.applyConsumableTransform(player, stack, arm, f, f2, f3, matrices, oldHitting);
      } else if (useAction == ItemUseAnimation.BLOCK) {
         this.applyItemArmTransform(matrices, arm, f3);
         if (!(stack.getItem() instanceof ShieldItem)) {
            matrices.translate(n * -0.14142136F, 0.08F, 0.14142136F);
            matrices.mulPose(Axis.XP.rotationDegrees(-102.25F));
            matrices.mulPose(Axis.YP.rotationDegrees(n * 13.365F));
            matrices.mulPose(Axis.ZP.rotationDegrees(n * 78.05F));
         }
      } else if (useAction == ItemUseAnimation.BOW) {
         this.applyBowTransform(player, stack, arm, f, f3, matrices);
      } else if (useAction == ItemUseAnimation.SPEAR) {
         this.applySpearTransform(player, stack, arm, f, f3, matrices);
      } else if (useAction == ItemUseAnimation.BRUSH) {
         this.applyBrushTransform(matrices, f, arm, player);
      } else if (useAction == ItemUseAnimation.BUNDLE) {
         this.applyItemArmTransform(matrices, arm, f3);
         this.swingArm(f2, matrices, n, arm);
      }
   }

   @Unique
   private void applyBowTransform(AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float f, float f2, PoseStack matrices) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      this.applyItemArmTransform(matrices, arm, f2);
      matrices.translate(n * -0.2785682F, 0.18344387F, 0.15731531F);
      matrices.mulPose(Axis.XP.rotationDegrees(-13.935F));
      matrices.mulPose(Axis.YP.rotationDegrees(n * 35.3F));
      matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
      float f3 = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
      float f4 = f3 / 20.0F;
      f4 = (f4 * f4 + f4 * 2.0F) / 3.0F;
      if (f4 > 1.0F) {
         f4 = 1.0F;
      }

      this.applyChargeShake(matrices, f3, f4);
      matrices.translate(f4 * 0.0F, f4 * 0.0F, f4 * 0.04F);
      matrices.scale(1.0F, 1.0F, 1.0F + f4 * 0.2F);
      matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
   }

   @Unique
   private void applySpearTransform(AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float f, float f2, PoseStack matrices) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      this.applyItemArmTransform(matrices, arm, f2);
      matrices.translate(n * -0.5F, 0.7F, 0.1F);
      matrices.mulPose(Axis.XP.rotationDegrees(-55.0F));
      matrices.mulPose(Axis.YP.rotationDegrees(n * 35.3F));
      matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
      float f3 = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
      float f4 = f3 / 10.0F;
      if (f4 > 1.0F) {
         f4 = 1.0F;
      }

      this.applyChargeShake(matrices, f3, f4);
      matrices.translate(0.0F, 0.0F, f4 * 0.2F);
      matrices.scale(1.0F, 1.0F, 1.0F + f4 * 0.2F);
      matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
   }

   @Unique
   private void applyChargeShake(PoseStack matrices, float f, float f2) {
      if (f2 > 0.1F) {
         float f3 = Mth.sin((f - 0.1F) * 1.3F);
         float f4 = f3 * (f2 - 0.1F);
         matrices.translate(f4 * 0.0F, f4 * 0.004F, f4 * 0.0F);
      }
   }

   @Unique
   private void applyConsumableTransform(
      AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float f, float f2, float f3, PoseStack matrices, OldHitting oldHitting
   ) {
      boolean isEnabled = oldHitting.isEnabled();
      if (isEnabled && f2 != 0.0F) {
         int n = arm == HumanoidArm.RIGHT ? 1 : -1;
         matrices.translate(n * 0.56, -0.52 + f3 * -0.6, -0.72);
         float f4 = Mth.sin(f2 * f2 * (float) Math.PI);
         matrices.mulPose(Axis.YN.rotationDegrees(f4 * 20.0F));
         matrices.mulPose(Axis.ZN.rotationDegrees(f4 * 20.0F));
         matrices.mulPose(Axis.XN.rotationDegrees(f4 * 80.0F));
         matrices.translate(-0.8F, 0.2F, 0.0F);
         matrices.mulPose(Axis.YP.rotationDegrees(30.0F));
         matrices.mulPose(Axis.XP.rotationDegrees(-80.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(60.0F));
         matrices.scale(1.4F, 1.4F, 1.4F);
      } else {
         this.applyEatTransform(matrices, f, arm, stack, player);
         this.applyItemArmTransform(matrices, arm, f3);
         if (isEnabled) {
            this.applyConsumableSwingTransform(matrices, f2);
         }
      }
   }

   @Unique
   private void applyConsumableSwingTransform(PoseStack matrices, float f) {
      float f2 = Mth.sin(f * f * (float) Math.PI);
      float f3 = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
      matrices.mulPose(Axis.YP.rotationDegrees(f2 * -20.0F));
      matrices.mulPose(Axis.ZP.rotationDegrees(f3 * -20.0F));
      matrices.mulPose(Axis.XP.rotationDegrees(f3 * -80.0F));
   }

   @Shadow
   protected abstract void renderTwoHandedMap(PoseStack matrices, SubmitNodeCollector nodeCollector, int n, float f, float f2, float f3);

   @Shadow
   protected abstract void swingArm(float f, PoseStack matrices, int n, HumanoidArm arm);

   @Shadow
   protected abstract void applyEatTransform(PoseStack matrices, float f, HumanoidArm arm, ItemStack stack, Player player);

   @Shadow
   protected abstract void applyItemArmTransform(PoseStack matrices, HumanoidArm arm, float f);

   @Redirect(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;")
   )
   public ItemStack redirectUpdateMainHandItem(LocalPlayer player) {
      HandEvent handEvent = new HandEvent(InteractionHand.MAIN_HAND, player.getMainHandItem());
      if (player == Minecraft.getInstance().player) {
         Southside.INSTANCE.getEventBus().postCancellable(handEvent);
      }

      return handEvent.getItemStack();
   }

   @Shadow
   protected abstract void applyBrushTransform(PoseStack matrices, float f, HumanoidArm arm, Player player);

   @Redirect(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;")
   )
   public ItemStack redirectUpdateOffHandItem(LocalPlayer player) {
      HandEvent handEvent = new HandEvent(InteractionHand.OFF_HAND, player.getOffhandItem());
      if (player == Minecraft.getInstance().player) {
         Southside.INSTANCE.getEventBus().postCancellable(handEvent);
      }

      return handEvent.getItemStack();
   }

   @Shadow
   protected abstract void renderPlayerArm(PoseStack matrices, SubmitNodeCollector nodeCollector, int n, float f, float f2, HumanoidArm arm);

   @Shadow
   protected abstract void renderOneHandedMap(PoseStack matrices, SubmitNodeCollector nodeCollector, int n, float f, HumanoidArm arm, float f2, ItemStack stack);
}
