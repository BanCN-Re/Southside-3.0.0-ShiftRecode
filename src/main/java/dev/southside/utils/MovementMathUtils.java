package dev.southside.utils;

import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.Vec3;

public class MovementMathUtils {
   public static Vec3 computePosition(Vec3 vec, double d, double d2, boolean flag, float f) {
      if (!flag) {
         return new Vec3(0.0, vec.y, 0.0);
      }

      double d3 = vec.x * (1.0 - d2);
      double d4 = vec.z * (1.0 - d2);
      double d5 = d * d2;
      double d6 = Math.toRadians(f);
      double d7 = -Math.sin(d6) * d5 + d3;
      double d8 = Math.cos(d6) * d5 + d4;
      return new Vec3(d7, vec.y, d8);
   }

   public static boolean isValid(ItemUseAnimation useAction) {
      return useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK || useAction == ItemUseAnimation.BOW || useAction == ItemUseAnimation.CROSSBOW;
   }

   public static boolean isCrossbowItem(ItemStack stack) {
      return stack != null && stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
   }

   public static float computeFloat(float f, MovementInputState movementInputState) {
      boolean flag = movementInputState.isForward() && !movementInputState.isBackward();
      boolean flag2 = movementInputState.isBackward() && !movementInputState.isForward();
      boolean flag3 = movementInputState.isLeft() && !movementInputState.isRight();
      boolean flag4 = movementInputState.isRight() && !movementInputState.isLeft();
      float f2 = f;
      float f3 = 1.0F;
      if (flag2) {
         f2 = f + 180.0F;
         f3 = -0.5F;
      } else if (flag) {
         f3 = 0.5F;
      }

      if (flag3) {
         f2 -= 90.0F * f3;
      }

      if (flag4) {
         f2 += 90.0F * f3;
      }

      return f2;
   }

   public static boolean isValid() {
      if (IMinecraft.mc.player == null) {
         return false;
      }

      ItemStack mainHandStack = IMinecraft.mc.player.getMainHandItem();
      ItemStack offHandStack = IMinecraft.mc.player.getOffhandItem();
      return !mainHandStack.isEmpty() && !offHandStack.isEmpty() && (mainHandStack.getItem() == offHandStack.getItem() || isValid(mainHandStack.getUseAnimation()) && isValid(offHandStack.getUseAnimation()));
   }

   public static boolean isValidEx(ItemUseAnimation useAction) {
      return useAction == ItemUseAnimation.BOW || useAction == ItemUseAnimation.CROSSBOW || useAction == ItemUseAnimation.SPEAR;
   }
}
