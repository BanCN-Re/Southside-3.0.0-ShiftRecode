package dev.southside.module.impl.combat;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.ValuePair;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.EntityTargetUtils;
import dev.southside.utils.NumberValue;
import dev.southside.utils.ModeValue;
import dev.southside.utils.RotationManager;
import dev.southside.utils.PacketBlockBreaker;
import dev.southside.utils.Rotation;

public class FeetCity extends Module {
   @SerializedName("range")
   public final NumberValue range = new NumberValue("Range", 4.0, 2.5, 6.0, 0.1);
   @SerializedName("mode")
   public final ModeValue mode = new ModeValue("Mode", "Legit", "Legit", "ThroughWall");
   @SerializedName("autoTool")
   public final BooleanValue autoTool = new BooleanValue("Auto Tool", true);
   @SerializedName("swing")
   public final BooleanValue swing = new BooleanValue("Swing", true);
   @SerializedName("extraDelayMs")
   public final NumberValue extraDelayMs = new NumberValue("Extra Delay (ms)", 0.0, 0.0, 500.0, 5.0);
   @SerializedName("previousSlot")
   private int previousSlot = -1;
   @SerializedName("blockBreaker")
   private final PacketBlockBreaker blockBreaker = new PacketBlockBreaker();
   private static final long DEFAULT_LONG_VALUE = -4341282359304257527L;

   public FeetCity() {
      super(Category.Combat, "FeetCity", "挖掘敌人脚下的方块");
   }

   @Override
   public void onDisable() {
      this.performActionAlt();
      super.onDisable();
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() != Stage.POST
         && Minecraft.getInstance() != null
         && Minecraft.getInstance().player != null
         && Minecraft.getInstance().level != null) {
         this.blockBreaker.performActionEx();
         FeetCity.Entry entry = this.getEntry();
         if (entry == null) {
            this.performActionAlt();
         } else if (!this.mode.options[this.mode.getValue()].equalsIgnoreCase("ThroughWall") && !this.isBlockVisible(entry.getBlockPos())) {
            this.performActionAlt();
         } else if (!this.isValidBlockEx(entry.getBlockPos())) {
            this.performActionAlt();
         } else {
            this.updateBlock(entry.getBlockPos());
         }
      }
   }

   public FeetCity.Entry getEntry() {
      if (Module.mc.level != null && Module.mc.player != null) {
         Player player = null;
         BlockPos pos = null;
         double max_value = Double.MAX_VALUE;

         for (Player player2 : Module.mc.level.players()) {
            if (player2 != Module.mc.player && player2 != null && player2.isAlive() && !player2.isSpectator() && EntityTargetUtils.isLivingEntity(player2)) {
               BlockPos pos2 = this.findBlockPos(player2);
               if (pos2 != null) {
                  double dist = Module.mc.player.position().distanceToSqr(Vec3.atCenterOf(pos2));
                  double d = ((Number)this.range.getValue()).doubleValue();
                  if (!(dist > d * d) && (player == null || dist < max_value)) {
                     player = player2;
                     pos = pos2;
                     max_value = dist;
                  }
               }
            }
         }

         return player != null && pos != null ? new FeetCity.Entry(player, pos) : null;
      } else {
         return null;
      }
   }

   public BlockPos findBlockPos(Player player) {
      if (Module.mc.level == null) {
         return null;
      }

      BlockPos pos = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
      if (this.isValidBlock(pos)) {
         return pos;
      }

      BlockPos pos2 = pos.below();
      return this.isValidBlock(pos2) ? pos2 : null;
   }

   public boolean isValidBlock(BlockPos pos) {
      if (Module.mc.level == null) {
         return false;
      }

      BlockState blockState = Module.mc.level.getBlockState(pos);
      return !blockState.isAir() && blockState.getDestroySpeed(Module.mc.level, pos) >= 0.0F;
   }

   public boolean isValidBlockEx(BlockPos pos) {
      if (Module.mc.player == null) {
         return false;
      }

      double dist = Module.mc.player.position().distanceToSqr(Vec3.atCenterOf(pos));
      double d = ((Number)this.range.getValue()).doubleValue();
      return dist <= d * d;
   }

   public boolean isBlockVisible(BlockPos pos) {
      if (Module.mc.player != null && Module.mc.level != null) {
         Vec3 eyePos = Module.mc.player.getEyePosition();
         BlockHitResult hitResult = Module.mc
            .level
            .clip(new ClipContext(eyePos, Vec3.atCenterOf(pos), Block.COLLIDER, Fluid.NONE, Module.mc.player));
         return hitResult.getType() == Type.MISS || hitResult.getType() == Type.BLOCK && hitResult.getBlockPos().equals(pos);
      } else {
         return false;
      }
   }

   public Direction getDirection(BlockPos pos) {
      if (Module.mc.player == null) {
         return null;
      } else if (Module.mc.player.pick(5.0, Module.mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), false) instanceof BlockHitResult hitResult
         && hitResult.getBlockPos().equals(pos)) {
         return hitResult.getDirection();
      } else {
         Vec3 eyePos = Module.mc.player.getEyePosition();
         Vec3 delta = Vec3.atCenterOf(pos).subtract(eyePos);
         return Direction.getApproximateNearest(delta.x, delta.y, delta.z).getOpposite();
      }
   }

   public void updateBlock(BlockPos pos) {
      if (Module.mc.level != null && Module.mc.gameMode != null && Module.mc.player != null) {
         BlockState blockState = Module.mc.level.getBlockState(pos);
         if (!blockState.isAir() && !(blockState.getDestroySpeed(Module.mc.level, pos) < 0.0F)) {
            this.performAction(blockState);
            Direction direction = this.getDirection(pos);
            if (direction == null) {
               this.performActionAlt();
            } else {
               Rotation rotation = RotationManager.computeRotation(
                  RotationManager.mc.player.getEyePosition(), Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(direction.getUnitVec3i()).scale(0.5)), false
               );
               if (rotation != null) {
                  RotationManager.rotationRequests.add(new ValuePair<>(rotation, 1));
               }

               if (!this.blockBreaker.isValidBlock(pos)) {
                  this.blockBreaker.isValid(pos, direction, ((Number)this.extraDelayMs.getValue()).longValue(), this::TargetData);
               }

               if ((Boolean)this.swing.getValue() && Module.mc.player.attackAnim <= 0.0F) {
                  Module.mc.player.swing(InteractionHand.MAIN_HAND);
               }
            }
         } else {
            this.performActionAlt();
         }
      }
   }

   public void performAction(BlockState state) {
      if ((Boolean)this.autoTool.getValue() && Module.mc.player != null) {
         int n = -1;
         float f = 1.0F;

         for (int i = 0; i < (int)DEFAULT_LONG_VALUE; i++) {
            ItemStack stack = Module.mc.player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
               float miningSpeedMultiplier = stack.getDestroySpeed(state);
               if (miningSpeedMultiplier > f) {
                  f = miningSpeedMultiplier;
                  n = i;
               }
            }
         }

         if (n != -1 && dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory()) != n) {
            if (this.previousSlot == -1) {
               this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory());
            }

            dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), n);
         }
      }
   }

   private void performActionAlt() {
      this.blockBreaker.performAction();
      this.performActionImpl();
   }

   public void TargetData(BlockPos pos, BlockState state) {
      this.performActionImpl();
   }

   public void performActionImpl() {
      if (Module.mc.player != null && this.previousSlot != -1) {
         dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), this.previousSlot);
         this.previousSlot = -1;
      }
   }

   public record Entry(Player player, BlockPos blockPos) {
      public Player getPlayer() {
         return this.player;
      }

      public BlockPos getBlockPos() {
         return this.blockPos;
      }
   }
}
