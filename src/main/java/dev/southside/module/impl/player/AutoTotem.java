package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.PacketUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import dev.southside.utils.NumberValue;

public class AutoTotem extends Module {
   @SerializedName("health")
   public final NumberValue health = new NumberValue("Health", 3, 0, 20);
   @SerializedName("previousSlot")
   private int previousSlot = -1;
   @SerializedName("swapPending")
   private boolean swapPending;

   public AutoTotem() {
      super(Category.Player, "AutoTotem");
   }

   @EventTarget
   public void onClientPlayerEntity(ClientPlayerEntityEvent clientPlayerEntityEvent) {
      if (mc2.player != null && mc2.gameMode != null) {
         if (this.isValidAlt()) {
            if (this.previousSlot != -1) {
               dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), this.previousSlot);
               this.previousSlot = -1;
            }

            this.swapPending = false;
         } else {
            int n = this.isValidEx() ? this.computeInt() : -1;
            if (n == -1) {
               this.performActionAlt();
            } else {
               this.onKeyTyped(n);
            }
         }
      }
   }

   private boolean isValidEx() {
      float f = mc2.player.hasEffect(MobEffects.ABSORPTION) ? mc2.player.getAbsorptionAmount() : 0.0F;
      return mc2.player.getHealth() + f <= ((Number)this.health.getValue()).doubleValue() || mc2.player.fallDistance > 10.0F && !mc2.player.isFallFlying();
   }

   private int computeInt() {
      if (mc2.player.getMainHandItem().getItem() == Items.TOTEM_OF_UNDYING) {
         return dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
      }

      for (int i = 0; i < 9; i++) {
         if (mc2.player.getInventory().getItem(i).getItem() == Items.TOTEM_OF_UNDYING) {
            return i;
         }
      }

      return -1;
   }

   private void onKeyTyped(int n) {
      if (this.previousSlot == -1) {
         this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
      }

      if (dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory()) != n) {
         dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n);
         dev.southside.patch.McAccess.ensureHasSentCarriedItem(mc2.gameMode);
      }

      if (!this.swapPending && dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory()) == n) {
         this.swapPending = true;
         PacketUtils.sendPacketDirect(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
      }
   }

   private boolean isValidAlt() {
      return mc2.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING;
   }

   private void performActionAlt() {
      if (!this.isValidAlt()) {
         this.swapPending = false;
      }

      this.previousSlot = -1;
   }
}
