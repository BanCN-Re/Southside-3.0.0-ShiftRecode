package dev.southside.module.impl.combat;

import com.google.gson.annotations.SerializedName;
import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.EntityEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.EnchantmentUtils;
import dev.southside.utils.ModeValue;
import dev.southside.utils.MovementFreezeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

public class Criticals extends Module {
   public static final ModeValue mode = new ModeValue("Mode", "Switch", "Switch", "Stuck", "Packet");
   @SerializedName("previousSlot")
   private int previousSlot;
   @SerializedName("attackCounter")
   private int attackCounter;
   @SerializedName("fakeCritReady")
   private boolean fakeCritReady;

   public Criticals() {
      super(Category.Combat, "Criticals", "idk");
   }

   @EventTarget
   public void onEntity(EntityEvent entityEvent) {
      if (mode.getDisplayTextEx().equalsIgnoreCase("Stuck") && entityEvent.phase == Stage.PRE) {
         this.attackCounter++;
         if (this.attackCounter % 2 == 0) {
            this.fakeCritReady = true;
         }
      }

      if (mode.getDisplayTextEx().equalsIgnoreCase("Switch")) {
         if (entityEvent.phase == Stage.PRE) {
            this.performActionAlt();
         } else if (this.previousSlot != -1) {
            this.sendPacket();
         }
      }
   }

   private void performActionAlt() {
      short s = 19773;
      this.previousSlot = -1;
      long l = 7401734771046767675L;
      InventoryMenu playerScreenHandler = Module.mc.player.inventoryMenu;
      double d = 0.0;
      int n = -1;

      for (int i = 36; i < 45; i++) {
         ItemStack stack = playerScreenHandler.getSlot(i).getItem();
         if (!stack.isEmpty() && dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory()) != i - 36) {
            double d2 = 0.0;
            if (stack.isEnchanted()) {
               d2 += EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack) * 0.5;
            }

            if (d2 > d) {
               d = d2;
               n = i - 36;
            }
         }
      }

      if (n != -1 && dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory()) != n) {
         this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory());
         dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), n);
      }
   }

   private void sendPacket() {
      dev.southside.patch.McAccess.setSelectedSlot(Module.mc.player.getInventory(), this.previousSlot);
      int selectedSlot = dev.southside.patch.McAccess.getSelectedSlot(Module.mc.player.getInventory());
      if (selectedSlot != dev.southside.patch.McAccess.getCarriedIndex(Module.mc.gameMode)) {
         dev.southside.patch.McAccess.setCarriedIndex(Module.mc.gameMode, selectedSlot);
         dev.southside.patch.McAccess.getGameModeConnection(Module.mc.gameMode).send(new ServerboundSetCarriedItemPacket(dev.southside.patch.McAccess.getCarriedIndex(Module.mc.gameMode)));
      }
   }

   @EventTarget
   public void onClientPlayerEntity(ClientPlayerEntityEvent clientPlayerEntityEvent) {
      if (mode.getDisplayTextEx().equalsIgnoreCase("Stuck")) {
         if (KillAura.target != null && Southside.INSTANCE.getModuleManager().getModule(KillAura.class).isValidTarget(KillAura.target)) {
            if (Module.mc.player.fallDistance > 0.0F && !this.fakeCritReady && Module.mc.player.getDeltaMovement().y < 0.05) {
               this.performActionImpl();
            } else if (this.fakeCritReady) {
               this.fakeCritReady = false;
            }
         } else {
            this.attackCounter = 0;
         }
      }
   }

   private void performActionImpl() {
      if (Minecraft.getInstance() != null && Minecraft.getInstance().player != null && Minecraft.getInstance().level != null) {
         if (MovementFreezeManager.mc.player.getDeltaMovement() != null && !MovementFreezeManager.activeValue && MovementFreezeManager.mc.player != null && !MovementFreezeManager.active) {
            MovementFreezeManager.active = true;
            MovementFreezeManager.vector = MovementFreezeManager.mc.player.getDeltaMovement();
            MovementFreezeManager.factor = MovementFreezeManager.mc.player.fallDistance;
         }
      }
   }
}
