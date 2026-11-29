package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ForwardEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.event.events.XEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.impl.world.Scaffold;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.SlotIndexMapper;
import dev.southside.utils.NumberValue;
import dev.southside.utils.InventoryUtils;
import dev.southside.utils.ModeValue;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public class AutoOffhand extends Module {
   private static final List<Item> THROWABLE_PRIORITY = List.of(Items.SNOWBALL, Items.EGG);
   @SerializedName("minHealth")
   public final NumberValue minHealth = new NumberValue("Min Health", 8.0F, 1.0F, 24.0F, 0.5F);
   @SerializedName("healItem")
   public final ModeValue healItem = new ModeValue("Heal Item", "Golden Apple", "Golden Apple", "Healing Potion");
   @SerializedName("bedwars")
   public final BooleanValue bedwars = new BooleanValue("Bedwars", false);
   @SerializedName("swapCooldownTicks")
   private int swapCooldownTicks;
   @SerializedName("sprintBlocked")
   private boolean sprintBlocked;

   public AutoOffhand() {
      super(Category.Player, "AutoOffhand", "自动副手");
   }

   @Override
   public void onDisable() {
      this.swapCooldownTicks = 0;
      this.sprintBlocked = false;
      super.onDisable();
   }

   @EventTarget
   public void onForward(ForwardEvent forwardEvent) {
      if (this.sprintBlocked && mc2.player != null && (!mc2.options.keyJump.isDown() || !mc2.player.onGround())) {
         mc2.options.keySprint.setDown(false);
         mc2.player.setSprinting(false);
         forwardEvent.setSprint(false);
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState() == Stage.POST) {
         this.sprintBlocked = false;
      }
   }

   @EventTarget
   public void onX(XEvent xevent) {
      if (xevent.getPhase() == Stage.PRE
         && mc2.player != null
         && mc2.level != null
         && mc2.getConnection() != null
         && !mc2.player.isDeadOrDying()
         && !(mc2.screen instanceof InventoryScreen)) {
         if (mc2.player.isUsingItem() || mc2.player.swinging || mc2.options.keyUse.isDown()) {
            this.swapCooldownTicks = 4;
         } else if (this.swapCooldownTicks > 0) {
            this.swapCooldownTicks--;
         } else {
            ItemStack offHandStack = mc2.player.getOffhandItem();
            if (mc2.player.getHealth() + mc2.player.getAbsorptionAmount() <= ((Number)this.minHealth.getValue()).doubleValue()) {
               this.performAction(offHandStack);
            } else {
               if ((Boolean)this.bedwars.getValue()) {
                  int n = this.computeIntEx();
                  if (n != -1) {
                     if (!isValidItemAlt(offHandStack)) {
                        this.sendPacket(n);
                     }

                     return;
                  }

                  if (isValidItemAlt(offHandStack)) {
                     return;
                  }
               }

               boolean isValidItemImpl = isValidItemImpl(offHandStack);
               int n2 = this.computeInt();
               if (n2 != -1) {
                  if (!isValidItemImpl) {
                     this.sendPacket(n2);
                  }
               } else if (!isValidItemImpl) {
                  this.performAction(offHandStack);
               }
            }
         }
      }
   }

   private void performAction(ItemStack stack) {
      int n = this.computeIntAlt();
      if (n != -1 && !this.isValidItem(stack)) {
         this.sendPacket(n);
      }
   }

   private int computeInt() {
      ItemStack stack = Stream.<ItemStack>concat(dev.southside.patch.McAccess.getInventoryItems(mc2.player.getInventory()).stream(), InventoryUtils.getArmorItems(mc2.player.getInventory()).stream())
         .filter(InventoryUtils::isValidItemAlt)
         .max(Comparator.comparingInt(ItemStack::getCount))
         .orElse(null);
      if (stack != null) {
         for (int i = 0; i < 9; i++) {
            if (mc2.player.getInventory().getItem(i) == stack) {
               return i;
            }
         }
      }

      for (Item item : THROWABLE_PRIORITY) {
         int n = this.computeInt(item);
         if (n != -1) {
            return n;
         }
      }

      return -1;
   }

   private int computeIntEx() {
      for (int i = 8; i >= 0; i--) {
         if (isValidItemAlt(mc2.player.getInventory().getItem(i))) {
            return i;
         }
      }

      return -1;
   }

   private int computeInt(Item item) {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() == item) {
            return i;
         }
      }

      return -1;
   }

   private int computeIntAlt() {
      if (!this.healItem.matches("Healing Potion")) {
         int n = this.computeInt(Items.ENCHANTED_GOLDEN_APPLE);
         return n != -1 ? n : this.computeInt(Items.GOLDEN_APPLE);
      }

      int n2 = -1;
      int min_value = Integer.MIN_VALUE;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (isValidItemEx(stack)) {
            int n3 = computeInt(stack);
            if (n3 > min_value) {
               min_value = n3;
               n2 = i;
            }
         }
      }

      return n2;
   }

   private boolean isValidItem(ItemStack stack) {
      return this.healItem.matches("Healing Potion")
         ? isValidItemEx(stack)
         : !stack.isEmpty() && (stack.getItem() == Items.GOLDEN_APPLE || stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE);
   }

   private static boolean isValidItemEx(ItemStack stack) {
      Item item = stack.getItem();
      if (!stack.isEmpty() && (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION)) {
         PotionContents orDefault = (PotionContents)stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
         return orDefault.is(Potions.HEALING) || orDefault.is(Potions.STRONG_HEALING);
      } else {
         return false;
      }
   }

   private static int computeInt(ItemStack stack) {
      Item item = stack.getItem();
      int n = item == Items.SPLASH_POTION ? 3000 : (item == Items.POTION ? 2000 : (item == Items.LINGERING_POTION ? 1000 : 0));
      return n + stack.getCount();
   }

   private static boolean isValidItemAlt(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem && SlotIndexMapper.isValid(stack.getItem());
   }

   private static boolean isValidItemImpl(ItemStack stack) {
      return !stack.isEmpty() && THROWABLE_PRIORITY.contains(stack.getItem());
   }

   private void sendPacket(int n) {
      if (n >= 0 && n < 9 && mc2.gameMode != null && mc2.player.connection != null) {
         if (!Southside.INSTANCE.getModuleManager().getModule(Scaffold.class).isEnabled()) {
            this.sprintBlocked = true;
         }

         if (!dev.southside.patch.McAccess.getWasSprinting(mc2.player)) {
            ItemStack stack = mc2.player.getInventory().getItem(n);
            if (stack.isEmpty() || !ItemStack.isSameItem(stack, mc2.player.getOffhandItem())) {
               int syncId = mc2.player.inventoryMenu.containerId;
               mc2.gameMode.handleInventoryMouseClick(syncId, n + 36, 40, ClickType.SWAP, mc2.player);
               mc2.player.connection.send(new ServerboundContainerClosePacket(syncId));
               this.swapCooldownTicks = Math.max(this.swapCooldownTicks, 3);
            }
         }
      }
   }
}
