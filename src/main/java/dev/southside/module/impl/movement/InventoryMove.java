package dev.southside.module.impl.movement;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.ScreenEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.event.events.XEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.KeyBindHandler;
import dev.southside.utils.NanoTimer;
import java.util.concurrent.LinkedBlockingQueue;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;

public class InventoryMove extends Module {
   @SerializedName("clickQueue")
   private final LinkedBlockingQueue<Packet<?>> clickQueue = new LinkedBlockingQueue<>();
   @SerializedName("screenCloseTimer")
   private final NanoTimer screenCloseTimer = new NanoTimer();
   @SerializedName("sprintRestoreTimer")
   private final NanoTimer sprintRestoreTimer = new NanoTimer();
   @SerializedName("inHandledScreen")
   private boolean inHandledScreen;
   @SerializedName("closeIntercepted")
   private boolean closeIntercepted;
   @SerializedName("closePending")
   private boolean closePending;
   @SerializedName("interceptInputPackets")
   private boolean interceptInputPackets;
   @SerializedName("wasSprintingOnClose")
   private boolean wasSprintingOnClose;
   @SerializedName("sprintKeyHeldOnClose")
   private boolean sprintKeyHeldOnClose;

   public InventoryMove() {
      super(Category.Movement, "InventoryMove", "在物品栏中移动");
   }

   @Override
   public void onEnable() {
      this.performActionDirect();
   }

   @Override
   public void onDisable() {
      this.performActionAlt();
      this.performActionDirect();
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.performActionDirect();
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (mc2.player != null && mc2.screen instanceof AbstractContainerScreen) {
         this.setPressed(mc2.options.keyUp);
         this.setPressed(mc2.options.keyDown);
         this.setPressed(mc2.options.keyLeft);
         this.setPressed(mc2.options.keyRight);
         this.setPressed(mc2.options.keyJump);
         this.setPressed(mc2.options.keySprint);
         this.setPressed(mc2.options.keyUse);
      }
   }

   @EventTarget(priority = 200)
   public void onX(XEvent xevent) {
      if (mc2.screen != null && !(mc2.screen instanceof ChatScreen)) {
         if (xevent.getPhase() == Stage.PRE) {
            boolean flag = mc2.screen instanceof AbstractContainerScreen;
            if (this.inHandledScreen && !flag) {
               this.inHandledScreen = false;
               this.interceptInputPackets = false;
            }

            if (flag) {
               this.inHandledScreen = true;
               this.closeIntercepted = true;
               this.interceptInputPackets = true;
            }
         } else if (xevent.getPhase() == Stage.POST && this.closeIntercepted && this.closePending && this.screenCloseTimer.hasTimePassed(100L)) {
            this.closePending = false;
            this.closeIntercepted = false;
            mc2.setScreen(null);
            this.performActionImpl();
            this.performActionAlt();
            this.performActionDirect();
         }
      }
   }

   @EventTarget
   public void onScreen(ScreenEvent screenEvent) {
      if (mc2.player != null && mc2.screen instanceof AbstractContainerScreen && this.closeIntercepted && screenEvent.screen == null) {
         this.sprintKeyHeldOnClose = KeyBindHandler.isValid(mc2.options.keySprint);
         this.wasSprintingOnClose = mc2.player.isSprinting() || this.sprintKeyHeldOnClose;
         mc2.player.setSprinting(false);
         mc2.options.keySprint.setDown(false);
         mc2.options.keyUse.setDown(false);
         screenEvent.setCancelled(true);
         this.screenCloseTimer.reset();
         this.closePending = true;
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.getDirection() == TransferOrigin.SEND) {
         Packet packet = directionEvent.getPacket();
         if (!this.inHandledScreen || !(packet instanceof ServerboundContainerClickPacket) && !(packet instanceof ServerboundContainerClosePacket)) {
            if (this.interceptInputPackets && packet instanceof ServerboundPlayerInputPacket playerInputC2SPacket) {
               Input playerInput = playerInputC2SPacket.input();
               directionEvent.setCancelled(true);
               PacketUtils.sendPacketDirect(new ServerboundPlayerInputPacket(new Input(false, false, false, false, playerInput.jump(), playerInput.shift(), playerInput.sprint())));
            }
         } else {
            directionEvent.setCancelled(true);
            this.clickQueue.add(packet);
         }
      }
   }

   private void performActionAlt() {
      this.performActionImpl();
      boolean flag = false;

      Packet packet;
      while ((packet = this.clickQueue.poll()) != null) {
         if (packet instanceof ServerboundContainerClosePacket) {
            this.performActionImpl();
            flag = true;
         }

         PacketUtils.sendPacketDirect(packet);
      }

      if (flag && this.wasSprintingOnClose && mc2.player != null && this.sprintRestoreTimer.hasTimePassed(50L)) {
         this.sprintRestoreTimer.reset();
         if (this.isValidEx()) {
            mc2.player.setSprinting(true);
         }

         if (this.sprintKeyHeldOnClose) {
            mc2.options.keySprint.setDown(true);
         }
      }

      this.interceptInputPackets = false;
      this.setPressed(mc2.options.keyUse);
   }

   private boolean isValidEx() {
      return mc2.player != null
         && !mc2.player.isShiftKeyDown()
         && !mc2.player.isUsingItem()
         && !mc2.player.horizontalCollision
         && mc2.player.input.getMoveVector().y > 0.0F
         && KeyBindHandler.isValid(mc2.options.keyUp);
   }

   private void performActionImpl() {
      PacketUtils.sendPacketDirect(new ServerboundPlayerInputPacket(new Input(false, false, false, false, false, false, false)));
   }

   private void setPressed(KeyMapping keyBinding) {
      keyBinding.setDown(KeyBindHandler.isValid(keyBinding));
   }

   private void performActionDirect() {
      this.inHandledScreen = false;
      this.closeIntercepted = false;
      this.closePending = false;
      this.interceptInputPackets = false;
      this.wasSprintingOnClose = false;
      this.sprintKeyHeldOnClose = false;
      this.sprintRestoreTimer.reset();
      this.screenCloseTimer.reset();
      this.clickQueue.clear();
   }
}
