package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class PacketBlockBreaker implements IMinecraft {
   @SerializedName("targetPos")
   private BlockPos targetPos;
   @SerializedName("targetFace")
   private Direction targetFace = Direction.UP;
   @SerializedName("progress")
   private float progress;
   @SerializedName("breaking")
   private boolean breaking;
   @SerializedName("cooldownMillis")
   private long cooldownMillis;
   @SerializedName("nextBreakTime")
   private long nextBreakTime;
   @SerializedName("listener")
   private PacketBlockBreaker.Inner listener;
   @SerializedName("minimumCooldownMillis")
   private long minimumCooldownMillis;
   @SerializedName("swung")
   private boolean swung;

   private static boolean isValid() {
      return Minecraft.getInstance() != null && Minecraft.getInstance().player != null && Minecraft.getInstance().level != null;
   }

   private void sendSequencedPacket(Action action, BlockPos pos, Direction direction) {
      if (mc.player != null && mc.gameMode != null && mc.level != null) {
         dev.southside.patch.McAccess.startPrediction(mc.gameMode, mc.level, n -> new ServerboundPlayerActionPacket(action, pos, direction, n));
      }
   }

   private void reset() {
      this.nextBreakTime = System.currentTimeMillis() + Math.max(this.cooldownMillis, this.minimumCooldownMillis);
   }

   public boolean isValid(BlockPos pos, Direction direction, long l, @Nullable PacketBlockBreaker.Inner inner) {
      if (isValid() && mc.gameMode != null && pos != null && direction != null) {
         if (System.currentTimeMillis() < this.nextBreakTime) {
            return false;
         }

         LocalPlayer player = mc.player;
         if (player == null) {
            return false;
         }

         BlockState blockState = mc.level.getBlockState(pos);
         if (blockState.isAir()) {
            return false;
         }

         if (this.breaking && pos.equals(this.targetPos) && direction == this.targetFace) {
            return true;
         }

         if (this.breaking) {
            this.performAction();
         }

         this.targetPos = pos.immutable();
         this.targetFace = direction;
         this.progress = 0.0F;
         this.breaking = true;
         this.cooldownMillis = Math.max(0L, l);
         this.listener = inner;
         this.minimumCooldownMillis = getDurationMs(player);
         this.swung = false;
         this.sendSequencedPacket(Action.START_DESTROY_BLOCK, this.targetPos, this.targetFace);
         float f = blockState.getDestroyProgress(player, player.level(), this.targetPos);
         if (player.getAbilities().instabuild || f >= 1.0F) {
            player.swing(InteractionHand.MAIN_HAND);
            this.swung = true;
            this.progress = 1.0F;
            this.performAction(blockState);
         }

         return true;
      } else {
         return false;
      }
   }

   public void performAction() {
      if (this.breaking && this.targetPos != null && this.targetFace != null && mc.player != null) {
         if (!this.swung && mc.player != null) {
            mc.player.swing(InteractionHand.MAIN_HAND);
         }

         this.sendSequencedPacket(Action.ABORT_DESTROY_BLOCK, this.targetPos, this.targetFace);
         mc.level.destroyBlockProgress(mc.player.getId(), this.targetPos, -1);
         this.reset();
      }

      this.performActionAlt();
   }

   public BlockPos getTargetPos() {
      return this.targetPos;
   }

   public boolean isValidBlock(BlockPos pos) {
      return this.breaking && this.targetPos != null && this.targetPos.equals(pos);
   }

   public boolean isBreaking() {
      return this.breaking;
   }

   private static long getDurationMs(LocalPlayer player) {
      return player.getAbilities().instabuild ? 50L : 250L;
   }

   public void performActionEx() {
      if (this.breaking && isValid() && this.targetPos != null && this.targetFace != null) {
         BlockState blockState = mc.level.getBlockState(this.targetPos);
         LocalPlayer player = mc.player;
         if (player == null || mc.gameMode == null) {
            this.performAction();
         } else if (blockState.isAir()) {
            this.performAction();
         } else {
            float f = blockState.getDestroyProgress(player, player.level(), this.targetPos);
            if (!(f <= 0.0F)) {
               player.swing(InteractionHand.MAIN_HAND);
               this.swung = true;
               this.progress += f;
               mc.level.destroyBlockProgress(player.getId(), this.targetPos, (int)(this.progress * 10.0F) - 1);
               if (this.progress >= 1.0F) {
                  this.performAction(blockState);
               }
            }
         }
      }
   }

   private void performAction(BlockState state) {
      if (mc.player != null && mc.gameMode != null && this.targetPos != null && this.targetFace != null) {
         if (!this.swung && mc.player != null) {
            mc.player.swing(InteractionHand.MAIN_HAND);
            this.swung = true;
         }

         this.sendSequencedPacket(Action.STOP_DESTROY_BLOCK, this.targetPos, this.targetFace);
         mc.gameMode.destroyBlock(this.targetPos);
         mc.level.destroyBlockProgress(mc.player.getId(), this.targetPos, -1);
         this.reset();
         if (this.listener != null) {
            this.listener.updateBlock(this.targetPos, state);
         }
      }

      this.performActionAlt();
   }

   public void performActionAlt() {
      this.breaking = false;
      this.progress = 0.0F;
      this.targetPos = null;
      this.targetFace = Direction.UP;
      this.listener = null;
      this.minimumCooldownMillis = 0L;
      this.swung = false;
   }

   public interface Inner {
      void updateBlock(BlockPos pos, BlockState state);
   }
}
