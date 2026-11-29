package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.EntityEvent;
import dev.southside.event.events.HandEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.AttackTracker;
import dev.southside.utils.EnchantmentUtils;
import dev.southside.utils.PacketUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import dev.southside.utils.NumberValue;
import dev.southside.utils.InventoryUtils;

public class AutoTool extends Module {
   @SerializedName("autoWeapon")
   public final BooleanValue autoWeapon = new BooleanValue("AutoWeapon", false);
   @SerializedName("shieldBreak")
   public final BooleanValue shieldBreak = new BooleanValue("ShieldBreak", false);
   @SerializedName("maceOnFall")
   public final BooleanValue maceOnFall = new BooleanValue("Mace on Fall", true);
   @SerializedName("maceFallDistance")
   public final NumberValue maceFallDistance = new NumberValue("Mace Fall Distance", 4, 2, 10, 1);
   @SerializedName("checkGoldenAxe")
   public final BooleanValue checkGoldenAxe = new BooleanValue("Check Golden Axe", true);
   @SerializedName("spoofItem")
   public final BooleanValue spoofItem = new BooleanValue("Spoof Item", true);
   @SerializedName("returnDelay")
   public final NumberValue returnDelay = new NumberValue("Return Delay", 2, 0, 10, 1);
   @SerializedName("previousSlot")
   private int previousSlot = -1;
   @SerializedName("currentToolSlot")
   private int currentToolSlot = -1;
   @SerializedName("returnDelayTicks")
   private int returnDelayTicks;
   @SerializedName("shieldBreakPerformed")
   private boolean shieldBreakPerformed;
   @SerializedName("shieldBreakPacketSent")
   private boolean shieldBreakPacketSent;
   @SerializedName("miningToolSwitched")
   private boolean miningToolSwitched;

   public AutoTool() {
      super(Category.Player, "AutoTool", "自动打胶");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.hideIf(this.maceOnFall.getLabel(), () -> !(Boolean)this.autoWeapon.getValue());
      this.hideIf(this.maceFallDistance.getLabel(), () -> !(Boolean)this.autoWeapon.getValue() || !(Boolean)this.maceOnFall.getValue());
   }

   public void performActionAlt() {
      if ((Boolean)this.autoWeapon.getValue() && mc2.player != null && !isValidItemEx(mc2.player.getMainHandItem())) {
         if ((Boolean)this.maceOnFall.getValue() && mc2.player.fallDistance > ((Number)this.maceFallDistance.getValue()).floatValue()) {
            int n = this.computeInt();
            if (n != -1) {
               dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n);
               return;
            }
         }

         int n2 = this.computeIntEx();
         if (n2 != -1) {
            dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n2);
         }
      }
   }

   private int computeInt() {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() instanceof MaceItem) {
            return i;
         }
      }

      return -1;
   }

   private int computeIntEx() {
      int n = -1;
      float f = -1.0F;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (!stack.isEmpty()) {
            float f2;
            if (InventoryUtils.isSword(stack)) {
               f2 = InventoryUtils.computeFloatImpl(stack);
            } else {
               if (!(stack.getItem() instanceof AxeItem) || isValidItem(stack) || !InventoryUtils.isEmptyV3(stack)) {
                  continue;
               }

               f2 = this.computeFloat(stack);
            }

            if (f2 > f) {
               f = f2;
               n = i;
            }
         }
      }

      return n;
   }

   private int computeIntAlt() {
      int n = -1;
      float f = 0.0F;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (stack.getItem() instanceof AxeItem) {
            float f2 = this.computeFloat(stack);
            if (!(f > f2)) {
               f = f2;
               n = i;
            }
         }
      }

      return n;
   }

   private float computeFloat(ItemStack stack) {
      float f = 0.0F;
      if (InventoryUtils.isEmptyV3(stack)) {
         double d = mc2.player.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
            ? mc2.player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)
            : 0.0;
         f = (float)((ItemAttributeModifiers)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY))
            .compute(Attributes.ATTACK_DAMAGE, d, EquipmentSlot.MAINHAND);
      }

      int n = EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack);
      return n > 0 ? f + 1.25F * n : f;
   }

   private int computeInt(BlockState state) {
      int n = -1;
      float f = 1.0F;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc2.player.getInventory().getItem(i);
         if (!stack.isEmpty() && (!(Boolean)this.checkGoldenAxe.getValue() || !isValidItem(stack))) {
            float miningSpeedMultiplier = stack.getDestroySpeed(state);
            if (miningSpeedMultiplier > f) {
               f = miningSpeedMultiplier;
               n = i;
            }
         }
      }

      return n;
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (mc2.player != null && mc2.level != null) {
         if ((Boolean)this.shieldBreak.getValue() && this.shieldBreakPerformed && this.shieldBreakPacketSent) {
            this.performActionImpl();
            this.previousSlot = -1;
            this.shieldBreakPerformed = false;
            this.shieldBreakPacketSent = false;
         }

         if (mc2.gameMode != null && mc2.gameMode.isDestroying()) {
            if (!(mc2.hitResult instanceof BlockHitResult hitResult)) {
               return;
            }

            if (!this.miningToolSwitched) {
               this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
               this.miningToolSwitched = true;
               this.returnDelayTicks = 0;
            }

            int n = this.computeInt(mc2.level.getBlockState(hitResult.getBlockPos()));
            if (n != -1 && n != this.currentToolSlot) {
               this.currentToolSlot = n;
               dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), n);
            }
         } else if (this.miningToolSwitched && ++this.returnDelayTicks >= ((Number)this.returnDelay.getValue()).intValue()) {
            this.performActionImpl();
            this.previousSlot = -1;
            this.currentToolSlot = -1;
            this.returnDelayTicks = 0;
            this.miningToolSwitched = false;
         }
      }
   }

   private void performActionImpl() {
      if (this.previousSlot != -1) {
         dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), this.previousSlot);
      }
   }

   @EventTarget
   public void onEntity(EntityEvent entityEvent) {
      if (mc2.player != null && mc2.gameMode != null && entityEvent.phase == Stage.PRE) {
         if ((Boolean)this.shieldBreak.getValue()) {
            int n = this.computeIntAlt();
            if (entityEvent.entity instanceof Player player && isValidTarget(player) && n != -1) {
               this.currentToolSlot = n;
            }

            if (this.currentToolSlot != -1 && this.currentToolSlot == n) {
               this.previousSlot = dev.southside.patch.McAccess.getSelectedSlot(mc2.player.getInventory());
               dev.southside.patch.McAccess.setSelectedSlot(mc2.player.getInventory(), this.currentToolSlot);
            }

            if (n != -1 && mc2.player.getMainHandItem() == mc2.player.getInventory().getItem(n)) {
               entityEvent.setCancelled(true);
               if (!this.isValid(entityEvent)) {
                  return;
               }
            }
         }

         if (entityEvent.entity instanceof Player) {
            this.performActionAlt();
         }
      }
   }

   private boolean isValid(EntityEvent entityEvent) {
      for (int i = 0; i < 2; i++) {
         if (dev.southside.patch.McAccess.getMissTime(mc2) > 0) {
            return false;
         }

         if (mc2.hitResult == null) {
            if (mc2.gameMode.hasMissTime()) {
               dev.southside.patch.McAccess.setMissTime(mc2, 10);
            }

            return false;
         }

         dev.southside.patch.McAccess.ensureHasSentCarriedItem(mc2.gameMode);
         PacketUtils.sendPacket(ServerboundInteractPacket.createAttackPacket(entityEvent.entity, mc2.player.isShiftKeyDown()));
         mc2.player.attack(entityEvent.entity);
         mc2.player.resetAttackStrengthTicker();
         mc2.player.swing(InteractionHand.MAIN_HAND);
         AttackTracker.INSTANCE.performAction();
         this.shieldBreakPerformed = true;
      }

      return true;
   }

   @EventTarget
   public void onHand(HandEvent handEvent) {
      if (mc2.player != null && (Boolean)this.spoofItem.getValue() && handEvent.getHand() == InteractionHand.MAIN_HAND && this.miningToolSwitched && this.previousSlot != -1) {
         ItemStack stack = mc2.player.getInventory().getItem(this.previousSlot);
         if (!stack.isEmpty()) {
            handEvent.setItemStack(stack);
         }
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (mc2.player != null
         && (Boolean)this.shieldBreak.getValue()
         && directionEvent.getPacket() instanceof ServerboundInteractPacket playerInteractEntityC2SPacket
         && dev.southside.patch.McAccess.isAttackInteractPacket(playerInteractEntityC2SPacket)) {
         int n = this.computeIntAlt();
         if (n != -1 && mc2.player.getMainHandItem() == mc2.player.getInventory().getItem(n)) {
            this.shieldBreakPacketSent = true;
         }
      }
   }

   private static boolean isValidTarget(Player player) {
      return player.isBlocking() && (player.getMainHandItem().getItem() instanceof ShieldItem || player.getOffhandItem().getItem() instanceof ShieldItem);
   }

   private static boolean isValidItem(ItemStack stack) {
      return !stack.isEmpty()
         && (
            stack.getHoverName().getString().contains("一刀")
               || stack.getComponents() != null && stack.getComponents().toString().contains("一刀")
               || stack.getItem() == Items.GOLDEN_AXE && EnchantmentUtils.computeInt(Enchantments.SHARPNESS, stack) > 100
         );
   }

   private static boolean isValidItemEx(ItemStack stack) {
      return !stack.isEmpty()
         && (
            stack.getItem() == Items.END_CRYSTAL
               || stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE
               || isValidItem(stack)
               || stack.getItem() == Items.SLIME_BALL && !stack.has(DataComponents.CUSTOM_NAME)
         );
   }
}
