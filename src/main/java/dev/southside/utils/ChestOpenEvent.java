package dev.southside.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public class ChestOpenEvent {
   public Player player;
   public BlockPos pos;

   public BlockPos getPos() {
      return this.pos;
   }

   public Player getPlayer() {
      return this.player;
   }

   public ChestOpenEvent(Player player2, BlockPos pos2) {
      this.player = player2;
      this.pos = pos2;
   }
}
