package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.PacketUtils;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import dev.southside.utils.NumberValue;

public class NoFall extends Module {
   private static final double DEFAULT_DOUBLE = 1.0E-8;
   private static final int DEFAULT_INT = 40;
   private static final int DEFAULT_INT_VALUE = 20;
   @SerializedName("fallDistance")
   public final NumberValue fallDistance = new NumberValue("Fall Distance", 3.0F, 1.0F, 15.0F, 1.0F);
   @SerializedName("trackedPlayer")
   private LocalPlayer trackedPlayer;
   @SerializedName("state")
   private volatile NoFall.Mode state = NoFall.Mode.IDLE;
   @SerializedName("stateTicks")
   private int stateTicks;
   @SerializedName("correctionId")
   private int correctionId;
   @SerializedName("forcePositionUpdate")
   private boolean forcePositionUpdate;

   public NoFall() {
      super(Category.Player, "NoFall", "NoFallNoFallNoFallNoFallNoFallNoFall");
   }

   @Override
   public void onEnable() {
      this.performActionImpl();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      if (mc2.player != null && mc2.player == this.trackedPlayer && (this.isValidEx() || this.forcePositionUpdate)) {
         dev.southside.patch.McAccess.setPositionReminder(mc2.player, 20);
      }

      this.performActionImpl();
      super.onDisable();
   }

   public boolean isValidEx() {
      NoFall.Mode state2 = this.state;
      return state2 == NoFall.Mode.WAIT_CORRECTION || state2 == NoFall.Mode.WAIT_CONFIRM || state2 == NoFall.Mode.REPLACE_POSITION;
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.performActionImpl();
   }

   @EventTarget
   public void onClientPlayerEntity(ClientPlayerEntityEvent clientPlayerEntityEvent) {
      LocalPlayer player = mc2.player;
      if (player != null && mc2.level != null && player.isAlive()) {
         if (player != this.trackedPlayer) {
            this.performActionImpl();
            this.trackedPlayer = player;
         }

         if (this.forcePositionUpdate) {
            dev.southside.patch.McAccess.setPositionReminder(player, 20);
            this.forcePositionUpdate = false;
         }

         if (this.isValidEx()) {
            if (++this.stateTicks > 40) {
               dev.southside.patch.McAccess.setPositionReminder(player, 20);
               this.performActionAlt();
            }
         } else if (isValid(player) && this.isValidEx(player)) {
            if (this.state == NoFall.Mode.IDLE) {
               this.state = NoFall.Mode.WAIT_CONTACT;
            }
         } else {
            if (this.state == NoFall.Mode.WAIT_CONTACT) {
               this.performActionAlt();
            }
         }
      } else {
         this.performActionImpl();
      }
   }

   @EventTarget(priority = -200)
   public void onDirection(DirectionEvent directionEvent) {
      if (!directionEvent.isCancelled()) {
         if (!directionEvent.isValid()) {
            if (directionEvent.getPacket() instanceof ClientboundPlayerPositionPacket playerPositionLookS2CPacket) {
               LocalPlayer player = mc2.player;
               mc2.execute(
                  () -> {
                     if (this.isEnabled()
                        && player != null
                        && player == mc2.player
                        && player == this.trackedPlayer
                        && mc2.getConnection() != null
                        && mc2.getConnection().getConnection() == directionEvent.getClientConnection()
                        && this.isValidEx()) {
                        this.correctionId = playerPositionLookS2CPacket.id();
                        this.stateTicks = 0;
                        this.state = NoFall.Mode.WAIT_CONFIRM;
                     }
                  }
               );
            }
         } else {
            LocalPlayer player2 = mc2.player;
            if (player2 != null
               && player2 == this.trackedPlayer
               && mc2.level != null
               && mc2.getConnection() != null
               && mc2.getConnection().getConnection() == directionEvent.getClientConnection()
               && directionEvent.getClientConnection().isConnected()) {
               if (directionEvent.getPacket() instanceof ServerboundMovePlayerPacket playerMoveC2SPacket) {
                  if (this.state == NoFall.Mode.WAIT_CONTACT && playerMoveC2SPacket.isOnGround()) {
                     this.performAction(directionEvent, player2);
                  } else if (this.state == NoFall.Mode.REPLACE_POSITION && playerMoveC2SPacket instanceof PosRot) {
                     this.performAction(directionEvent, playerMoveC2SPacket, player2);
                  } else if (this.isValidEx()) {
                     directionEvent.setCancelled(true);
                  }
               } else if (this.state == NoFall.Mode.WAIT_CONFIRM
                  && directionEvent.getPacket() instanceof ServerboundAcceptTeleportationPacket teleportConfirmC2SPacket
                  && teleportConfirmC2SPacket.getId() == this.correctionId) {
                  try {
                     PacketUtils.sendPacketDirect(teleportConfirmC2SPacket);
                     directionEvent.setCancelled(true);
                     this.stateTicks = 0;
                     this.state = NoFall.Mode.REPLACE_POSITION;
                  } catch (RuntimeException e) {
                     this.performActionAlt();
                     throw e;
                  }
               }
            } else {
               this.performActionImpl();
            }
         }
      }
   }

   private void performAction(DirectionEvent directionEvent, LocalPlayer player) {
      if (LivingEntity.canGlideUsing(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) {
         this.performActionAlt();
      } else {
         this.state = NoFall.Mode.WAIT_CORRECTION;
         this.stateTicks = 0;

         try {
            PacketUtils.sendPacketDirect(new ServerboundPlayerCommandPacket(player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            directionEvent.setCancelled(true);
         } catch (RuntimeException e) {
            this.performActionAlt();
            throw e;
         }
      }
   }

   private void performAction(DirectionEvent directionEvent, ServerboundMovePlayerPacket playerMoveC2SPacket, LocalPlayer player) {
      double x = playerMoveC2SPacket.getX(player.getX());
      double d = playerMoveC2SPacket.getY(player.getY()) + 1.0E-8;
      double z = playerMoveC2SPacket.getZ(player.getZ());
      PosRot full = new PosRot(x, d, z, playerMoveC2SPacket.getYRot(player.getYRot()), playerMoveC2SPacket.getXRot(player.getXRot()), false, false);

      try {
         PacketUtils.sendPacketDirect(full);
         directionEvent.setCancelled(true);
         player.setPos(x, d, z);
         player.setOnGround(false);
         player.horizontalCollision = false;
         player.minorHorizontalCollision = false;
         player.verticalCollision = false;
         player.verticalCollisionBelow = false;
         player.resetFallDistance();
         this.forcePositionUpdate = true;
      } finally {
         this.performActionAlt();
      }
   }

   private static boolean isValid(LocalPlayer player) {
      return !player.onGround()
         && !player.isPassenger()
         && !player.getAbilities().mayfly
         && !player.getAbilities().flying
         && !player.isFallFlying()
         && !player.isInWater()
         && !player.isInLava()
         && !player.onClimbable()
         && player.getDeltaMovement().y < 0.0;
   }

   private boolean isValidEx(LocalPlayer player) {
      if (player.getType().is(EntityTypeTags.FALL_DAMAGE_IMMUNE)) {
         return false;
      }

      float f = (float)(player.fallDistance + Math.max(0.0, -player.getDeltaMovement().y));
      if (f < ((Number)this.fallDistance.getValue()).floatValue()) {
         return false;
      }

      float f2 = f - (float)player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
      return Math.ceil(f2 * player.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER)) > 0.0;
   }

   private void performActionAlt() {
      this.state = NoFall.Mode.IDLE;
      this.stateTicks = 0;
      this.correctionId = 0;
   }

   private void performActionImpl() {
      this.trackedPlayer = null;
      this.forcePositionUpdate = false;
      this.performActionAlt();
   }

   private enum Mode {
      IDLE,
      WAIT_CONTACT,
      WAIT_CORRECTION,
      WAIT_CONFIRM,
      REPLACE_POSITION;


      // $VF: synthetic method
      private static NoFall.Mode[] createValues() {
         return new NoFall.Mode[]{IDLE, WAIT_CONTACT, WAIT_CORRECTION, WAIT_CONFIRM, REPLACE_POSITION};
      }


   }
}
