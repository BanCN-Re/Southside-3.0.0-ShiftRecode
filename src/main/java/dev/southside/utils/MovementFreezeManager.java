package dev.southside.utils;

import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.PlayerPreMoveEvent;
import dev.southside.event.events.StateEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;

public final class MovementFreezeManager {
   public static final MovementFreezeManager INSTANCE = new MovementFreezeManager();
   public static int count = 0;
   public static boolean active = false;
   public static Vec3 vector;
   public static float factor = 0.0F;
   public static int countValue = 0;
   public static Minecraft mc = Minecraft.getInstance();
   public static boolean activeValue;

   private static boolean isValid() {
      return Minecraft.getInstance() == null || Minecraft.getInstance().player == null || Minecraft.getInstance().level == null;
   }

   public static void performAction() {
      if (mc.player != null && mc.level != null && !active) {
         vector = mc.player.getDeltaMovement();
         factor = mc.player.fallDistance;
         active = true;
      }
   }

   public static void performActionEx() {
      if (!isValid() && mc.player.getDeltaMovement() != null && vector != null) {
         active = false;
         count = 0;
         mc.player.setDeltaMovement(vector);
         vector = null;
         mc.player.fallDistance = factor;
      }
   }

   @EventTarget
   public void onClientPlayerEntity(ClientPlayerEntityEvent clientPlayerEntityEvent) {
      if (!isValid() && mc.player.getDeltaMovement() != null) {
         if (countValue > 0) {
            countValue--;
            if (!isValid() && mc.player.getDeltaMovement() != null && !activeValue && mc.player != null && !active) {
               active = true;
               vector = mc.player.getDeltaMovement();
               factor = mc.player.fallDistance;
            }
         }

         if (active) {
            performActionAlt();
         }
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (!isValid() && mc.player.getDeltaMovement() != null) {
         if (stateEvent.getState() == Stage.PRE) {
            activeValue = false;
            performActionEx();
         } else if (active) {
            performActionAlt();
         }
      }
   }

   @EventTarget
   public void onEntityGlowEvent2(PlayerPreMoveEvent playerPreMoveEvent) {
      if (!isValid() && mc.player.getDeltaMovement() != null && active) {
         playerPreMoveEvent.setCancelled(true);
      }
   }

   private static void performActionAlt() {
      mc.player.setDeltaMovement(vector);
      mc.player.fallDistance = factor;
   }

   public static void handlePacket(Packet<?> packet) {
      if (!isValid() && mc.player.getDeltaMovement() != null) {
         if (packet instanceof ClientboundSetEntityMotionPacket entityVelocityUpdateS2CPacket && active && mc.player.getId() == entityVelocityUpdateS2CPacket.getId()) {
            vector = new Vec3(entityVelocityUpdateS2CPacket.getXa() / 8000.0, entityVelocityUpdateS2CPacket.getYa() / 8000.0, entityVelocityUpdateS2CPacket.getZa() / 8000.0);
         }

         if (packet instanceof ClientboundExplodePacket explosionS2CPacket && active) {
            explosionS2CPacket.playerKnockback().ifPresent(MovementFreezeManager::performAction);
         }
      }
   }

   public static void onKeyTyped(int n) {
      if (!isValid()) {
         countValue = n;
      }
   }

   public static void performAction(Vec3 vec) {
      vector.add(vec.x, vec.y, vec.z);
   }
}
