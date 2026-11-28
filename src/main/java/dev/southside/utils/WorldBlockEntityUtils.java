package dev.southside.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public class WorldBlockEntityUtils {
   public static Iterable<BlockEntity> getIterable() {
      return LoadedBlockEntityIterator::new;
   }

   public static boolean isValidBlock(BlockPos pos) {
      return IMinecraft.mc.player != null && IMinecraft.mc.level != null ? IMinecraft.mc.level.getBlockState(pos).isAir() : false;
   }
}
