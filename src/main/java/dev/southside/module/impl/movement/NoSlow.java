package dev.southside.module.impl.movement;

import com.google.gson.annotations.SerializedName;
import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.SlowDownEvent;
import dev.southside.event.events.RightClickEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.DisableRotationEvent;
import dev.southside.event.events.FovMultiplierEvent;
import dev.southside.event.events.ItemUseEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.impl.world.Scaffold;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.InteractionStateFlags;
import dev.southside.utils.BlinkUtils;
import dev.southside.utils.MovementMathUtils;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.ServerPacketManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.HitResult.Type;
import dev.southside.utils.MovementUtils;

public class NoSlow extends Module {
   public static boolean activeValue;
   @SerializedName("old")
   public final BooleanValue old = new BooleanValue("Old", false);
   @SerializedName("bowNoSlow")
   public final BooleanValue bowNoSlow = new BooleanValue("BowNoSlow", true);
   @SerializedName("useBlink")
   public final BooleanValue useBlink = new BooleanValue("Use Blink", true);
   @SerializedName("flushPending")
   private boolean flushPending;
   @SerializedName("skipNext")
   private boolean skipNext;
   @SerializedName("swapPending")
   private boolean swapPending;
   @SerializedName("lagTicks")
   private int lagTicks;
   @SerializedName("bypassPrimed")
   private boolean bypassPrimed;
   @SerializedName("holdingPackets")
   private boolean holdingPackets;

   public NoSlow() {
      super(Category.Movement, "NoSlow", "666这个入开挂了，使用不减速。。");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.addDependency(this.useBlink.getLabel(), this.old.getLabel());
      this.hideIf(this.bowNoSlow.getLabel(), this.old::getValue);
      this.addListener(this.old.getLabel(), (Runnable) this::performActionAlt);
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (!(Boolean)this.old.getValue() && mc2.player != null && !this.skipNext && directionEvent.getDirection() == TransferOrigin.SEND) {
         if (directionEvent.getPacket() instanceof ServerboundPlayerActionPacket playerActionC2SPacket && playerActionC2SPacket.getAction() == Action.RELEASE_USE_ITEM && activeValue) {
            this.flushPending = true;
         } else if (directionEvent.getPacket() instanceof ServerboundUseItemPacket playerInteractItemC2SPacket) {
            ItemStack stackInHand = mc2.player.getItemInHand(playerInteractItemC2SPacket.getHand());
            if (MovementMathUtils.isCrossbowItem(stackInHand) || isValidItemEx(stackInHand)) {
               return;
            }

            ItemUseAnimation useAction = stackInHand.getUseAnimation();
            if (!this.isValid(useAction)) {
               return;
            }

            activeValue = true;
            if (!MovementMathUtils.isValid() && (useAction == ItemUseAnimation.EAT || useAction == ItemUseAnimation.DRINK)) {
               directionEvent.setCancelled(true);
               this.performActionSafe();
               this.swapPending = true;
               InteractionHand hand = playerInteractItemC2SPacket.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
               PacketUtils.sendPacketDirect(new ServerboundUseItemPacket(hand, playerInteractItemC2SPacket.getSequence(), playerInteractItemC2SPacket.getYRot(), playerInteractItemC2SPacket.getXRot()));
            }

            ServerPacketManager.performAction();
         }
      }
   }

   @EventTarget
   public void onCustomEvent2(RightClickEvent rightClickEvent) {
      if (!(Boolean)this.old.getValue() && mc2.hitResult != null && mc2.hitResult.getType() != Type.MISS) {
         this.skipNext = true;
      }
   }

   @EventTarget
   public void onClientPlayerEntityEvent2(SlowDownEvent slowDownEvent) {
      if (mc2.player != null) {
         if (!(Boolean)this.old.getValue()) {
            if (activeValue && !this.skipNext && !isValidItemEx(mc2.player.getUseItem()) && this.isValid(mc2.player.getUseItem().getUseAnimation())) {
               slowDownEvent.setCancelled(true);
               mc2.player.setSprinting(true);
            }
         } else {
            if (mc2.player.getTicksUsingItem() % 3 == 0 || this.isValidEx()) {
               this.bypassPrimed = false;
            } else if (!this.bypassPrimed) {
               this.bypassPrimed = true;
            } else {
               slowDownEvent.setCancelled(true);
               mc2.player.setSprinting(true);
            }
         }
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (!(Boolean)this.old.getValue() && mc2.player != null && stateEvent.getState() != Stage.POST) {
         this.skipNext = false;
         if (this.flushPending) {
            this.performActionImpl();
            this.flushPending = false;
         }

         int n = MovementMathUtils.isValidEx(mc2.player.getUseItem().getUseAnimation()) ? 35 : 32;
         if (activeValue && ServerPacketManager.active && ServerPacketManager.count >= n) {
            this.flushPending = true;
            mc2.options.keyUse.setDown(false);
         }

         if (this.swapPending && !activeValue && !mc2.player.isUsingItem() && !ServerPacketManager.active) {
            this.performActionDirect();
         }
      }
   }

   @EventTarget
   public void onHandEvent2(ItemUseEvent itemUseEvent) {
      if (!(Boolean)this.old.getValue()
         && mc2.player != null
         && mc2.level != null
         && itemUseEvent.getHand() == InteractionHand.MAIN_HAND
         && !isValidItem(itemUseEvent.getItemStack())
         && isValidItem(mc2.player.getOffhandItem())) {
         if (itemUseEvent.getItemStack().is(Items.FIRE_CHARGE)) {
            this.skipNext = true;
         } else {
            InteractionResult actionResult = itemUseEvent.getItemStack().copy().getItem().use(mc2.level, mc2.player, InteractionHand.MAIN_HAND);
            if (actionResult instanceof Success) {
               this.skipNext = true;
            } else {
               itemUseEvent.setCancelled(true);
            }
         }
      }
   }

   @EventTarget
   public void onDisableRotation(DisableRotationEvent disableRotationEvent) {
      if (!(Boolean)this.old.getValue()) {
         if (activeValue && Southside.INSTANCE.getModuleManager().getModule(Scaffold.class).isEnabled()) {
            ServerPacketManager.performActionImpl();
            activeValue = false;
         }
      } else if (mc2.player != null && mc2.level != null && (Boolean)this.useBlink.getValue()) {
         if (this.holdingPackets && !BlinkUtils.blinking) {
            this.holdingPackets = false;
            this.lagTicks = 0;
         }

         if (this.holdingPackets) {
            this.lagTicks++;
         }

         if (mc2.player.getTicksUsingItem() > 16 && !this.isValidEx() && BlinkUtils.startBlink()) {
            this.holdingPackets = true;
            this.lagTicks = mc2.player.getTicksUsingItem();
            mc2.options.keyUse.setDown(false);
         }

         if (this.holdingPackets && this.lagTicks >= 32) {
            this.performActionCustom();
         }
      } else {
         this.performActionCustom();
      }
   }

   @EventTarget
   public void onFovMultiplier(FovMultiplierEvent fovMultiplierEvent) {
      if ((Boolean)this.old.getValue() && mc2.player != null && MovementUtils.isValid() && mc2.player.isUsingItem()) {
         fovMultiplierEvent.setFovMultiplier2(1.0F);
      }
   }

   @Override
   public void onDisable() {
      this.performActionAlt();
   }

   private void performActionAlt() {
      this.performActionCustom();
      this.bypassPrimed = false;
      if (activeValue || this.swapPending) {
         this.performActionImpl();
      }

      this.skipNext = false;
      this.flushPending = false;
   }

   private void performActionImpl() {
      ServerPacketManager.performActionImpl();
      this.performActionDirect();
      activeValue = false;
   }

   private void performActionDirect() {
      if (this.swapPending) {
         this.performActionSafe();
         this.swapPending = false;
      }
   }

   private void performActionSafe() {
      PacketUtils.sendPacketDirect(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
      InteractionStateFlags.activeValue = true;
   }

   private boolean isValid(ItemUseAnimation useAction) {
      return switch (useAction) {
         case EAT, DRINK, SPEAR -> true;
         case BOW, CROSSBOW -> this.bowNoSlow.getValue();
         default -> false;
      };
   }

   private static boolean isValidItem(ItemStack stack) {
      return switch (stack.getUseAnimation()) {
         case EAT, DRINK, SPEAR, BOW, CROSSBOW -> true;
         default -> false;
      };
   }

   private static boolean isValidItemEx(ItemStack stack) {
      return stack.is(Items.MUSHROOM_STEW) || stack.is(Items.RABBIT_STEW) || stack.is(Items.BEETROOT_SOUP) || stack.is(Items.SUSPICIOUS_STEW);
   }

   private boolean isValidEx() {
      return mc2.player.getUseItem().getItem() instanceof BowItem || mc2.player.getUseItem().getItem() instanceof CrossbowItem;
   }

   private void performActionCustom() {
      if (this.holdingPackets) {
         BlinkUtils.stopBlink();
         this.holdingPackets = false;
      }

      this.lagTicks = 0;
   }
}
