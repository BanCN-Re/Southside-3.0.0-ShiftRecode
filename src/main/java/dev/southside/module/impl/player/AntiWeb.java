package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.NumberValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class AntiWeb extends Module {
   @SerializedName("recycleTick")
   public final NumberValue recycleTick = new NumberValue("Recycle Tick", 10, 5, 20, 1);
   @SerializedName("waterPlacement")
   private BlockPos waterPlacement;
   @SerializedName("recycleTicks")
   private int recycleTicks;

   public AntiWeb() {
      super(Category.Player, "AntiWeb", "Anti Webs");
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.waterPlacement = null;
      this.recycleTicks = 0;
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.PRE && mc2.player != null && mc2.level != null) {
         BlockPos blockPos = mc2.player.blockPosition();
         if (this.waterPlacement == null && mc2.level.getBlockState(blockPos).is(Blocks.COBWEB)) {
            this.updateBlock(blockPos);
         } else if (this.waterPlacement != null) {
            this.recycleTicks++;
            if (this.recycleTicks >= ((Number)this.recycleTick.getValue()).intValue() || !isValid(mc2.level, this.waterPlacement)) {
               this.performActionAlt();
            }
         }
      }
   }

   private void updateBlock(BlockPos pos) {
      int n = this.computeInt(Items.WATER_BUCKET);
      if (n != -1) {
         BlockPos pos2 = findBlockPos(mc2.level, pos);
         if (pos2 != null && this.isKeyDown(n)) {
            this.waterPlacement = pos2;
            this.recycleTicks = 0;
         }
      }
   }

   private void performActionAlt() {
      int n = this.computeInt(Items.BUCKET);
      if (n != -1 && this.isKeyDown(n)) {
         this.waterPlacement = null;
         this.recycleTicks = 0;
      }
   }

   private boolean isKeyDown(int n) {
      if (mc2.player != null && mc2.gameMode != null) {
         int selectedSlot = dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
         float pitch = mc2.player.getXRot();

         try {
            dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n);
            mc2.player.setXRot(90.0F);
            dev.southside.patch.McAccess.startUseItem(mc2);
            return true;
         } finally {
            mc2.player.setXRot(pitch);
            dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), selectedSlot);
         }
      } else {
         return false;
      }
   }

   private int computeInt(Item item) {
      for (int i = 0; i < 9; i++) {
         if (mc2.player.getInventory().getItem(i).getItem() == item) {
            return i;
         }
      }

      return -1;
   }

   private static BlockPos findBlockPos(Level world, BlockPos pos) {
      BlockPos[] posArray = new BlockPos[]{
         pos.above(), pos.north(), pos.south(), pos.east(), pos.west(), pos.above().north(), pos.above().south(), pos.above().east(), pos.above().west()
      };

      for (BlockPos pos2 : posArray) {
         if (world.getBlockState(pos2).isAir() && !world.getBlockState(pos2.below()).isAir()) {
            return pos2;
         }
      }

      return null;
   }

   private static boolean isValid(Level world, BlockPos pos) {
      MutableBlockPos mutablePos = new MutableBlockPos();

      for (int i = -1; i <= 1; i++) {
         for (int j = -1; j <= 1; j++) {
            for (int k = -1; k <= 1; k++) {
               mutablePos.set(pos.getX() + i, pos.getY() + j, pos.getZ() + k);
               if (world.getBlockState(mutablePos).is(Blocks.COBWEB)) {
                  return true;
               }
            }
         }
      }

      return false;
   }
}
