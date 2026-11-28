package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import java.util.LinkedHashSet;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ChestTracker implements IMinecraft, IChatFeedback {
   @SerializedName("pendingOpenChests")
   public Queue pendingOpenChests = new LinkedBlockingQueue();
   @SerializedName("openedChests")
   public Queue<BlockPos> openedChests = new LinkedBlockingQueue<>();
   @SerializedName("openedChestHistory")
   public Set openedChestHistory = new LinkedHashSet();
   @SerializedName("chestPositions")
   public Set chestPositions = new LinkedHashSet();

   public void remove(BlockPos pos) {
      if (this.pendingOpenChests.remove(pos)) {
         this.openedChests.offer(pos);
      } else if (!this.openedChests.contains(pos)) {
         this.chestPositions.add(pos);
      }
   }

   public BlockPos findBlockPos() {
      Screen currentScreen = mc.screen;
      return currentScreen instanceof ContainerScreen && !this.openedChests.isEmpty() ? this.openedChests.peek() : null;
   }

   public Set getChestPositions() {
      return this.chestPositions;
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.pendingOpenChests.clear();
      this.openedChestHistory.clear();
      this.chestPositions.clear();
      this.openedChests.clear();
   }

   public void performAction() {
      while (!this.openedChests.isEmpty()) {
         BlockPos pos = this.openedChests.poll();
         if (pos != null) {
            this.openedChestHistory.add(pos);
            if (this.openedChests.remove(pos)) {
               this.openedChestHistory.add(pos);
            }

            this.chestPositions.add(pos);
         }
      }
   }

   public Queue getPendingOpenChests() {
      return this.pendingOpenChests;
   }

   public Queue<BlockPos> getOpenedChests() {
      return this.openedChests;
   }

   public Set getOpenedChestHistory() {
      return this.openedChestHistory;
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.getPacket() instanceof ClientboundBlockEventPacket blockEventS2CPacket) {
         if (mc.level != null) {
            BlockState blockState = mc.level.getBlockState(blockEventS2CPacket.getPos());
            if (blockState.getBlock() instanceof ChestBlock && blockEventS2CPacket.getB0() == 1 && blockEventS2CPacket.getB1() == 1) {
               this.remove(blockEventS2CPacket.getPos());
            }
         }
      } else if (directionEvent.getPacket() instanceof ServerboundUseItemOnPacket playerInteractBlockC2SPacket) {
         BlockPos blockPos = playerInteractBlockC2SPacket.getHitResult().getBlockPos();
         if (mc.level != null) {
            BlockState blockState2 = mc.level.getBlockState(blockPos);
            if (blockState2.getBlock() instanceof ChestBlock && !this.openedChests.contains(blockPos) && !this.pendingOpenChests.contains(blockPos)) {
               this.pendingOpenChests.offer(blockPos);
            }
         }
      }
   }
}
