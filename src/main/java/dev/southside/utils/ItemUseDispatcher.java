package dev.southside.utils;

import dev.southside.Southside;
import dev.southside.event.events.ItemUseEvent;
import dev.southside.event.events.RightClickEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Fail;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class ItemUseDispatcher implements IMinecraft {
   public static boolean isValid() {
      RightClickEvent rightClickEvent = new RightClickEvent();
      Southside.INSTANCE.getEventBus().postCancellable(rightClickEvent);
      return rightClickEvent.isCancelled();
   }

   public static void performAction() {
      if (!isValid() && !mc.gameMode.isDestroying()) {
         dev.southside.patch.McAccess.setRightClickDelay(mc, 4);
         if (!mc.player.isHandsBusy()) {
            for (InteractionHand hand : InteractionHand.values()) {
               ItemStack stackInHand = mc.player.getItemInHand(hand);
               if (!stackInHand.isItemEnabled(mc.level.enabledFeatures())) {
                  return;
               }

               if (mc.hitResult != null) {
                  if (mc.hitResult.getType().equals(Type.ENTITY)) {
                     EntityHitResult crosshairTarget = (EntityHitResult)mc.hitResult;
                     Entity entity = crosshairTarget.getEntity();
                     if (!mc.level.getWorldBorder().isWithinBounds(entity.blockPosition())) {
                        return;
                     }

                     InteractionResult actionResult = mc.gameMode.interactAt(mc.player, entity, crosshairTarget, hand);
                     if (!actionResult.consumesAction()) {
                        actionResult = mc.gameMode.interact(mc.player, entity, hand);
                     }

                     if (actionResult instanceof Success success) {
                        if (success.swingSource() == SwingSource.CLIENT) {
                           mc.player.swing(hand);
                        }

                        return;
                     }
                  }

                  if (mc.hitResult.getType().equals(Type.BLOCK)) {
                     BlockHitResult crosshairTarget2 = (BlockHitResult)mc.hitResult;
                     int count = stackInHand.getCount();
                     InteractionResult actionResult2 = mc.gameMode.useItemOn(mc.player, hand, crosshairTarget2);
                     if (actionResult2 instanceof Success success2) {
                        if (success2.swingSource() == SwingSource.CLIENT) {
                           mc.player.swing(hand);
                           if (!stackInHand.isEmpty() && (stackInHand.getCount() != count || mc.player.hasInfiniteMaterials())) {
                              mc.gameRenderer.itemInHandRenderer.itemUsed(hand);
                           }
                        }

                        return;
                     }

                     if (actionResult2 instanceof Fail) {
                        return;
                     }
                  }
               }

               if (!stackInHand.isEmpty() && !isValid(hand, stackInHand) && mc.gameMode.useItem(mc.player, hand) instanceof Success success3) {
                  if (success3.swingSource() == SwingSource.CLIENT) {
                     mc.player.swing(hand);
                  }

                  mc.gameRenderer.itemInHandRenderer.itemUsed(hand);
                  return;
               }
            }
         }
      }
   }

   public static boolean isValid(InteractionHand hand, ItemStack stack) {
      ItemUseEvent itemUseEvent = new ItemUseEvent(hand, stack);
      Southside.INSTANCE.getEventBus().postCancellable(itemUseEvent);
      return itemUseEvent.isCancelled();
   }
}
