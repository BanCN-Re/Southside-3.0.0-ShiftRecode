package dev.southside.module.impl.player;

import dev.southside.event.EventTarget;
import dev.southside.event.events.RightClickEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.PacketUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.BlockLookUtils;

public class GhostHand extends Module {
   private static final double DEFAULT_DOUBLE = 4.5;
   private static final double DEFAULT_DOUBLE_VALUE = 0.1;
   private static final long DEFAULT_LONG_VALUE = -318851113560309715L;

   public GhostHand() {
      super(Category.Player, "GhostHand");
   }

   public boolean hasChestCollision(BlockPos pos, Vec3 vec) {
      return pos != null
         && vec != null
         && vec.x >= pos.getX() + 0.1
         && vec.x <= pos.getX() + 0.9
         && vec.y >= pos.getY() + 0.1
         && vec.y <= pos.getY() + 0.9
         && vec.z >= pos.getZ() + 0.1
         && vec.z <= pos.getZ() + 0.9;
   }

   public BlockHitResult raycastForChest() {
      if (mc2.player != null && mc2.level != null) {
         float tickDelta = mc2.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         Vec3 cameraPosVec = mc2.player.getEyePosition(tickDelta);
         Vec3 vec = mc2.player.getViewVector(tickDelta).scale(0.1);
         int n = (int)DEFAULT_LONG_VALUE;

         for (int i = 0; i <= n; i++) {
            BlockPos pos = new BlockPos((int)Math.floor(cameraPosVec.x), (int)Math.floor(cameraPosVec.y), (int)Math.floor(cameraPosVec.z));
            if (this.isValidBlock(mc2.level.getBlockState(pos)) && this.hasChestCollision(pos, cameraPosVec)) {
               return BlockLookUtils.raycast(mc2.player.getYRot(), mc2.player.getXRot());
            }

            cameraPosVec = cameraPosVec.add(vec);
         }

         return null;
      } else {
         return null;
      }
   }

   @EventTarget
   public void onCustomEvent2(RightClickEvent rightClickEvent) {
      if (mc2.player != null && mc2.level != null) {
         if (!(
            mc2.hitResult instanceof BlockHitResult hitResult
               && hitResult.getType() == Type.BLOCK
               && this.isValidBlock(mc2.level.getBlockState(hitResult.getBlockPos()))
         )) {
            BlockHitResult hitResult2 = this.raycastForChest();
            if (hitResult2 != null) {
               PacketUtils.sendSequencedPacket(n -> getPlayerInteractBlockC2SPacket(hitResult2, n));
               rightClickEvent.setCancelled(true);
            }
         }
      }
   }

   public static ServerboundUseItemOnPacket getPlayerInteractBlockC2SPacket(BlockHitResult hitResult, int n) {
      return new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hitResult, n);
   }

   public boolean isValidBlock(BlockState state) {
      return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof EnderChestBlock || state.getBlock() instanceof ShulkerBoxBlock;
   }
}
