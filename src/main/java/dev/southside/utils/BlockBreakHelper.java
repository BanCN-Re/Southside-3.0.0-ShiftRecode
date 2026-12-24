package dev.southside.utils;

import dev.southside.utils.player.Swings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class BlockBreakHelper implements IMinecraft {
   private static BlockPos targetPos;
   private static Direction direction;
   private static boolean active;
   private static float factor;

   private BlockBreakHelper() {
   }

   private static void sendSequencedPacket(Action action, BlockPos pos, Direction direction2) {
      if (mc.gameMode != null && mc.level != null) {
         dev.southside.patch.McAccess.startPrediction(mc.gameMode, mc.level, n -> new ServerboundPlayerActionPacket(action, pos, direction2, n));
      }
   }

   public static void performAction(BlockHitResult hitResult) {
      if (hitResult != null && mc.player != null && mc.gameMode != null && mc.level != null) {
         BlockPos blockPos = hitResult.getBlockPos();
         Direction side = hitResult.getDirection();
         BlockState blockState = mc.level.getBlockState(blockPos);
         if (!blockState.isAir() && !(blockState.getDestroySpeed(mc.level, blockPos) < 0.0F)) {
            if (targetPos == null || !targetPos.equals(blockPos) || direction != side) {
               performActionEx();
               targetPos = blockPos.immutable();
               direction = side;
               factor = 0.0F;
            }

            if (!active) {
               Swings.attack(mc.player, InteractionHand.MAIN_HAND);
               sendSequencedPacket(Action.START_DESTROY_BLOCK, targetPos, direction);
               active = true;
            }
         }
      }
   }

   public static void performActionEx(BlockHitResult hitResult) {
      if (hitResult != null && mc.player != null && mc.gameMode != null && mc.level != null) {
         BlockPos blockPos = hitResult.getBlockPos();
         Direction side = hitResult.getDirection();
         BlockState blockState = mc.level.getBlockState(blockPos);
         if (!blockState.isAir() && !(blockState.getDestroySpeed(mc.level, blockPos) < 0.0F)) {
            if (targetPos == null || !targetPos.equals(blockPos) || direction != side) {
               targetPos = blockPos.immutable();
               direction = side;
            }

            Swings.attack(mc.player, InteractionHand.MAIN_HAND);
            sendSequencedPacket(Action.STOP_DESTROY_BLOCK, targetPos, direction);
            mc.gameMode.destroyBlock(targetPos);
            mc.level.destroyBlockProgress(mc.player.getId(), targetPos, -1);
            performAction();
         } else {
            performAction();
         }
      }
   }

   public static void performAction(BlockHitResult hitResult, boolean flag) {
      if (hitResult != null && mc.player != null && mc.gameMode != null && mc.level != null) {
         BlockPos blockPos = hitResult.getBlockPos();
         Direction side = hitResult.getDirection();
         BlockState blockState = mc.level.getBlockState(blockPos);
         if (!blockState.isAir() && !(blockState.getDestroySpeed(mc.level, blockPos) < 0.0F)) {
            if (targetPos == null || !targetPos.equals(blockPos) || direction != side) {
               performActionEx();
               targetPos = blockPos.immutable();
               direction = side;
               active = false;
               factor = 0.0F;
            }

            if (!flag && !mc.player.getAbilities().instabuild) {
               if (!active) {
                  sendSequencedPacket(Action.START_DESTROY_BLOCK, targetPos, direction);
                  active = true;
               }

               float f = blockState.getDestroyProgress(mc.player, mc.player.level(), targetPos);
               if (f <= 0.0F) {
                  return;
               }

               Swings.attack(mc.player, InteractionHand.MAIN_HAND);
               factor += f;
               mc.level.destroyBlockProgress(mc.player.getId(), targetPos, Math.max(0, (int)(factor * 10.0F) - 1));
               if (factor >= 1.0F) {
                  sendSequencedPacket(Action.STOP_DESTROY_BLOCK, targetPos, direction);
                  mc.gameMode.destroyBlock(targetPos);
                  mc.level.destroyBlockProgress(mc.player.getId(), targetPos, -1);
                  performAction();
               }
            } else {
               Swings.attack(mc.player, InteractionHand.MAIN_HAND);
               sendSequencedPacket(Action.START_DESTROY_BLOCK, blockPos, side);
               sendSequencedPacket(Action.STOP_DESTROY_BLOCK, blockPos, side);
               mc.gameMode.destroyBlock(blockPos);
               mc.level.destroyBlockProgress(mc.player.getId(), blockPos, -1);
               performAction();
            }
         }
      }
   }

   public static void performAction() {
      targetPos = null;
      direction = null;
      active = false;
      factor = 0.0F;
   }

   public static void performActionEx() {
      if (mc.player != null && mc.gameMode != null && mc.level != null && active && targetPos != null && !mc.level.getBlockState(targetPos).isAir()) {
         sendSequencedPacket(Action.ABORT_DESTROY_BLOCK, targetPos, direction != null ? direction : Direction.UP);
         mc.level.destroyBlockProgress(mc.player.getId(), targetPos, -1);
      }

      performAction();
   }
}
