package dev.southside.utils;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VoidCheckUtils {
   public static boolean isValid(double d) {
      for (double i = 0.0; i < d; i++) {
         BlockPos pos = BlockPos.containing(IMinecraft.mc.player.getX(), IMinecraft.mc.player.getY() - i, IMinecraft.mc.player.getZ());
         BlockState blockState = IMinecraft.mc.level.getBlockState(pos);
         if (!blockState.isAir()
            && !IMinecraft.mc
               .level
               .getBlockCollisions(IMinecraft.mc.player, new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1))
               .iterator()
               .hasNext()) {
            return true;
         }
      }

      return false;
   }

   public static boolean isValid() {
      if (IMinecraft.mc.player != null && IMinecraft.mc.level != null) {
         Vec3 pos = IMinecraft.mc.player.position();
         BlockPos pos2 = new BlockPos(
            (int)Math.floor(pos.x + Math.sin(Math.toRadians(IMinecraft.mc.player.getYRot())) * 0.8),
            (int)Math.floor(pos.y),
            (int)Math.floor(pos.z + -Math.cos(Math.toRadians(IMinecraft.mc.player.getYRot())) * 0.8)
         );
         if (IMinecraft.mc.level.getBlockState(pos2).getBlock() == Blocks.LAVA) {
            return false;
         }

         BlockPos pos3 = pos2.below();
         BlockState blockState = IMinecraft.mc.level.getBlockState(pos3);
         if (blockState.getBlock() == Blocks.LAVA) {
            return false;
         }

         if (blockState.isAir()) {
            if (pos3.getY() < IMinecraft.mc.level.getMinY()) {
               return false;
            }

            if (IMinecraft.mc.level.getBlockState(pos3.below()).isAir()) {
               return pos3.below().getY() >= IMinecraft.mc.level.getMinY() && !IMinecraft.mc.level.getBlockState(pos3.below().below()).isAir();
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean isValid(Vec3 vec) {
      return isValidBlock(IMinecraft.mc.level.getBlockState(new BlockPos((int)vec.x, (int)vec.y, (int)vec.z)).getBlock());
   }

   public static List<ValuePair<BlockPos, Block>> collectItems(int n) {
      ArrayList list = new ArrayList();
      if (Minecraft.getInstance().level != null && Minecraft.getInstance().player != null) {
         for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
               for (int k = -n; k <= n; k++) {
                  double x = Minecraft.getInstance().player.getX();
                  double y = Minecraft.getInstance().player.getY();
                  double z = Minecraft.getInstance().player.getZ();
                  BlockPos pos = new BlockPos((int)(i + x), (int)(j + y), (int)(k + z));
                  list.add(new ValuePair<>(pos, Minecraft.getInstance().level.getBlockState(pos).getBlock()));
               }
            }
         }

         return list;
      } else {
         return null;
      }
   }

   public static boolean isValidBlock(Block block) {
      return !(block instanceof LiquidBlock)
         && !(block instanceof AirBlock)
         && !(block instanceof ChestBlock)
         && !(block instanceof FurnaceBlock)
         && !(block instanceof LadderBlock)
         && !(block instanceof TntBlock);
   }
}
