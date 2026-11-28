package dev.southside.module.impl.movement;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.EntityGlowEvent;
import dev.southside.event.events.XEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.TimerSpeedManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.IText;
import dev.southside.utils.NumberValue;

public class LongJump2 extends Module {
   @SerializedName("timer")
   public final NumberValue timer = new NumberValue("Timer", 2.0F, 1.0F, 3.0F, 0.05);
   @SerializedName("phase")
   private LongJump2.Mode phase = LongJump2.Mode.STARTING;
   @SerializedName("jumpTicks")
   private int jumpTicks;
   @SerializedName("waitingTicks")
   private int waitingTicks;
   @SerializedName("cancelNextMove")
   private boolean cancelNextMove;

   public LongJump2() {
      super(Category.Movement, "LongJump2");
   }

   @Override
   public void onEnable() {
      this.performActionAlt();
   }

   @Override
   public void onDisable() {
      TimerSpeedManager.setTimerSpeed(1.0F);
      this.performActionAlt();
   }

   @EventTarget
   public void onEntityGlow(EntityGlowEvent entityGlowEvent) {
      if (mc2.player != null) {
         if (this.jumpTicks == 0) {
            mc2.player.jumpFromGround();
         } else if (this.jumpTicks == 1) {
            for (int i = 0; i < 10; i++) {
               PacketUtils.sendPacket(new StatusOnly(true, mc2.player.horizontalCollision));
            }

            if (mc2.gui != null) {
               mc2.gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(Component.literal("321")));
            }

            this.cancelNextMove = true;
            this.phase = LongJump2.Mode.WAITING;
         }

         this.jumpTicks++;
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (mc2.player != null) {
         if (directionEvent.getDirection() == TransferOrigin.SEND) {
            if (directionEvent.getPacket() instanceof ServerboundMovePlayerPacket && this.cancelNextMove) {
               this.cancelNextMove = false;
               directionEvent.setCancelled(true);
            }
         } else if (directionEvent.getPacket() instanceof ClientboundSetEntityMotionPacket entityVelocityUpdateS2CPacket && entityVelocityUpdateS2CPacket.getId() == mc2.player.getId() && entityVelocityUpdateS2CPacket.getMovement().y < 0.0) {
            this.setEnabled(false);
         } else if (directionEvent.getPacket() instanceof ClientboundPlayerPositionPacket) {
            this.phase = LongJump2.Mode.CORRECTED;
         }
      }
   }

   @EventTarget
   public void onX(XEvent xevent) {
      if (mc2.player != null && xevent.getPhase() != Stage.POST) {
         TimerSpeedManager.setTimerSpeed(((Number)this.timer.getValue()).floatValue());
         xevent.setPitch(xevent.getPitch() + (float)(Math.random() * 0.1));
         mc2.player.setDeltaMovement(mc2.player.getDeltaMovement().add(0.0, 0.42, 0.0));
         if (this.phase == LongJump2.Mode.CORRECTED) {
            this.phase = LongJump2.Mode.BOOSTING;
            this.waitingTicks = 0;
         } else if (this.phase == LongJump2.Mode.WAITING) {
            mc2.player.setDeltaMovement(mc2.player.getDeltaMovement().scale(0.0));
            this.cancelNextMove = true;
            if (++this.waitingTicks > 20) {
               this.setEnabled(false);
            }
         }
      }
   }

   private void performActionAlt() {
      this.phase = LongJump2.Mode.STARTING;
      this.jumpTicks = 0;
      this.waitingTicks = 0;
      this.cancelNextMove = false;
   }

   private enum Mode {
      STARTING,
      CORRECTED,
      BOOSTING,
      WAITING;


      // $VF: synthetic method
      private static LongJump2.Mode[] createValues() {
         return new LongJump2.Mode[]{STARTING, CORRECTED, BOOSTING, WAITING};
      }


   }
}
