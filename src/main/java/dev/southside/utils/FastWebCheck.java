package dev.southside.utils;

import dev.southside.anticheat.player.PlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

public class FastWebCheck implements IHackerPlayerCheck {
   private static final double DEFAULT_DOUBLE = 0.04;
   private static final int DEFAULT_INT = 20;

   @Override
   public void checkPlayer(PlayerData data) {
      Player player = data.getPlayer();
      int age = player.tickCount;
      if (IMinecraft.mc.level != null && player.isAlive()) {
         if (this.isValidTarget(player)) {
            double x = player.getDeltaMovement().x;
            double z = player.getDeltaMovement().z;
            double dist = Math.sqrt(x * x + z * z);
            if (dist > 0.04) {
               data.setFastWebCounter(data.getFastWebCounter() + 1);
               if (data.getFastWebCounter() >= 5) {
                  if (age - data.getLastFastWebFlagTick() > 20) {
                     data.addVl(Math.min((float)(dist / 0.04), 5.0F), "FastWeb");
                     data.setLastFastWebFlagTick(age);
                  }

                  data.setFastWebCounter(0);
               }
            }
         } else if (data.getFastWebCounter() > 0) {
            data.setFastWebCounter(data.getFastWebCounter() - 1);
         }
      }
   }

   public boolean isValidTarget(Player player) {
      BlockPos blockPos = player.blockPosition();

      for (int i = -1; i <= 1; i++) {
         for (int j = -1; j <= 1; j++) {
            for (int k = -1; k <= 1; k++) {
               if (IMinecraft.mc.level.getBlockState(blockPos.offset(i, j, k)).getBlock() == Blocks.COBWEB) {
                  return true;
               }
            }
         }
      }

      return false;
   }
}
