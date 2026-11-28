package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public class ChestOpenEvent {
   @SerializedName("player")
   public Player player;
   @SerializedName("pos")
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
