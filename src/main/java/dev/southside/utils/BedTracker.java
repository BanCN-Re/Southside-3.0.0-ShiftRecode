package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.StateEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;

public final class BedTracker {
   public static final BedTracker INSTANCE = new BedTracker();
   private static final Minecraft mc = Minecraft.getInstance();
   private static final int DEFAULT_INT = 20;
   @SerializedName("bedPosition")
   private BlockPos bedPosition;

   private BedTracker() {
   }

   public boolean isValid() {
      return this.bedPosition != null;
   }

   public BlockPos getBedPosition() {
      return this.bedPosition;
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.bedPosition = null;
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.PRE && mc.player != null && mc.level != null && this.bedPosition == null) {
         if (this.isValidEx()) {
            BlockPos blockPos = mc.player.blockPosition();

            for (int i = -20; i <= 20; i++) {
               for (int j = -20; j <= 20; j++) {
                  for (int k = -20; k <= 20; k++) {
                     BlockPos pos = blockPos.offset(i, j, k);
                     if (mc.level.getBlockState(pos).getBlock() instanceof BedBlock) {
                        this.bedPosition = pos;
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isValidEx() {
      for (int i = 0; i < 9; i++) {
         if (mc.player.getInventory().getItem(i).getItem() == Items.WOODEN_SWORD) {
            return true;
         }
      }

      return false;
   }
}
