package dev.southside.module.impl.misc;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ItemUseEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.PacketUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.HitResult.Type;

public class FuckOffHand extends Module {
   @SerializedName("pendingSwapBack")
   private boolean pendingSwapBack;

   public FuckOffHand() {
      super(Category.Misc, "FuckOffHand");
   }

   private static boolean isValidItem(ItemStack stack) {
      return stack != null && (stack.is(Items.SNOWBALL) || stack.is(Items.EGG));
   }

   @EventTarget
   public void onHandEvent2(ItemUseEvent itemUseEvent) {
      if (mc2.player != null
         && mc2.gameMode != null
         && mc2.hitResult != null
         && mc2.hitResult.getType() == Type.MISS
         && isValidItem(mc2.player.getOffhandItem())
         && !itemUseEvent.getItemStack().is(Items.FIRE_CHARGE)) {
         if (itemUseEvent.getHand() == InteractionHand.MAIN_HAND && !isValidItem(itemUseEvent.getItemStack())) {
            if (!(itemUseEvent.getItemStack().copy().getItem().use(mc2.level, mc2.player, InteractionHand.MAIN_HAND) instanceof Success)) {
               itemUseEvent.cancel();
            }
         } else {
            if (itemUseEvent.getHand() == InteractionHand.OFF_HAND && isValidItem(itemUseEvent.getItemStack())) {
               itemUseEvent.cancel();
               this.reset();
            }

            this.pendingSwapBack = true;
         }
      }
   }

   private void reset() {
      performActionAlt();
      ItemStack stack = mc2.player.getMainHandItem().copy();
      mc2.player.setItemInHand(InteractionHand.MAIN_HAND, mc2.player.getOffhandItem());
      mc2.player.setItemInHand(InteractionHand.OFF_HAND, stack);
      if (mc2.gameMode.useItem(mc2.player, InteractionHand.MAIN_HAND) instanceof Success success) {
         if (success.swingSource() == SwingSource.CLIENT) {
            mc2.player.swing(InteractionHand.MAIN_HAND);
         }

         mc2.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
      }
   }

   private static void performActionAlt() {
      PacketUtils.sendPacket(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.PRE && this.pendingSwapBack) {
         this.pendingSwapBack = false;
         if (mc2.player != null && !isValidItem(mc2.player.getOffhandItem())) {
            performActionAlt();
         }
      }
   }
}
