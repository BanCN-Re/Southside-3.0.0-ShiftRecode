package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.events.MinecraftClientEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.PacketUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.southside.utils.NumberValue;
import dev.southside.utils.InventoryUtils;
import dev.southside.utils.ElapsedTimer;

public class AutoSoup extends Module {
   @SerializedName("health")
   public final NumberValue health = new NumberValue("Health", 15, 0, 20, 1);
   @SerializedName("minDelay")
   public final NumberValue minDelay = new NumberValue("Min Delay", 300, 0, 1000, 1);
   @SerializedName("maxDelay")
   public final NumberValue maxDelay = new NumberValue("Max Delay", 500, 0, 1000, 1);
   @SerializedName("autoRefill")
   public final BooleanValue autoRefill = new BooleanValue("Auto Refill", false);
   @SerializedName("useTimer")
   private final ElapsedTimer useTimer = new ElapsedTimer();
   @SerializedName("refillTimer")
   private final ElapsedTimer refillTimer = new ElapsedTimer();
   private static final long n = 50L;

   public AutoSoup() {
      super(Category.Player, "AutoSoup", "自动喝汤");
   }

   @EventTarget
   public void onMinecraftClient(MinecraftClientEvent minecraftClientEvent) {
      if (mc2.player != null && mc2.gameMode != null) {
         if ((Boolean)this.autoRefill.getValue() && !dev.southside.patch.McAccess.getWasSprinting(mc2.player) && this.refillTimer.hasElapsed(n)) {
            this.performActionAlt();
            this.refillTimer.reset();
         }

         if (this.useTimer.hasElapsed(this.getDurationMs()) && mc2.player.tickCount > 10 && mc2.player.getHealth() < ((Number)this.health.getValue()).floatValue()) {
            int n2 = this.computeInt();
            if (n2 != -1) {
               this.onRotationApplied(n2);
            }

            this.useTimer.reset();
         }
      }
   }

   private void onRotationApplied(int n2) {
      int selectedSlot = dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
      dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n2);

      try {
         if (mc2.gameMode.useItem(mc2.player, InteractionHand.MAIN_HAND) instanceof Success success && success.swingSource() == SwingSource.CLIENT) {
            PacketUtils.sendPacket(new ServerboundSwingPacket(InteractionHand.MAIN_HAND));
         }

         ItemStack stack = mc2.player.getInventory().getItem(n2);
         if (stack.getItem() == Items.BOWL || stack.getItem() == Items.MUSHROOM_STEW) {
            mc2.getConnection().send(new ServerboundPlayerActionPacket(Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN));
            mc2.player.getInventory().setItem(n2, ItemStack.EMPTY);
         }
      } finally {
         dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), selectedSlot);
         dev.southside.patch.McAccess.ensureHasSentCarriedItem(mc2.gameMode);
      }
   }

   private void performActionAlt() {
      int n2 = InventoryUtils.computeInt(9, 36, Items.MUSHROOM_STEW);
      if (n2 != -1) {
         for (int i = 0; i < 9; i++) {
            if (mc2.player.getInventory().getItem(i).isEmpty()) {
               mc2.gameMode.handleInventoryMouseClick(0, n2, i, ClickType.SWAP, mc2.player);
               return;
            }
         }
      }
   }

   private int computeInt() {
      for (int i = 0; i < 9; i++) {
         if (mc2.player.getInventory().getItem(i).getItem() == Items.MUSHROOM_STEW) {
            return i;
         }
      }

      return -1;
   }

   private long getDurationMs() {
      double d = ((Number)this.minDelay.getValue()).doubleValue();
      double d2 = ((Number)this.maxDelay.getValue()).doubleValue();
      return (long)(d + Math.random() * (d2 - d));
   }
}
