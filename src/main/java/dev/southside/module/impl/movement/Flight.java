package dev.southside.module.impl.movement;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.event.events.XEvent;
import dev.southside.event.events.PlayerMoveEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.BlinkUtils;
import dev.southside.utils.MovementMathUtils;
import dev.southside.utils.IText;
import dev.southside.utils.MillisTimer;
import dev.southside.utils.NumberValue;
import dev.southside.utils.ModeValue;
import dev.southside.utils.FakePlayerEntity;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.math.RandomUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.phys.Vec3;

public class Flight extends Module {
   @SerializedName("mode")
   public final ModeValue mode = new ModeValue("Mode", "Vanilla", "Vanilla", "Cubecraft", "CubeZoom");
   @SerializedName("horizontal")
   public final NumberValue horizontal = new NumberValue("Horizontal", 1.0F, 0.0F, 10.0F);
   @SerializedName("vertical")
   public final NumberValue vertical = new NumberValue("Vertical", 0.78F, 0.0F, 5.0F);
   @SerializedName("speed")
   public final NumberValue speed = new NumberValue("Speed", 0.33, 0.1, 0.34, 0.01);
   @SerializedName("releaseDelay")
   public final NumberValue releaseDelay = new NumberValue("Release Delay", 300, 100, 2000, 50);
   @SerializedName("viewBobbing")
   public final BooleanValue viewBobbing = new BooleanValue("View Bobbing", true);
   @SerializedName("releaseTimer")
   private final MillisTimer releaseTimer = new MillisTimer();
   @SerializedName("idleTimer")
   private final MillisTimer idleTimer = new MillisTimer();
   @SerializedName("jumpCooldownSet")
   private boolean jumpCooldownSet;
   @SerializedName("holdingPackets")
   private boolean holdingPackets;
   @SerializedName("fakePlayer")
   private FakePlayerEntity fakePlayer;
   private static final long n = 3000L;

   public Flight() {
      super(Category.Movement, "Flight");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.hideIf(this.horizontal.getLabel(), () -> this.mode.matches("Cubecraft"));
      this.hideIf(this.vertical.getLabel(), () -> this.mode.matches("Cubecraft"));
      this.hideIf(this.speed.getLabel(), () -> !this.mode.matches("Cubecraft"));
      this.hideIf(this.releaseDelay.getLabel(), () -> !this.mode.matches("CubeZoom"));
      this.hideIf(this.viewBobbing.getLabel(), () -> !this.mode.matches("CubeZoom"));
   }

   @Override
   public void onEnable() {
      this.jumpCooldownSet = false;
      this.idleTimer.reset();
      if (this.mode.matches("CubeZoom")) {
         if (mc2.player != null && mc2.level != null) {
            this.fakePlayer = new FakePlayerEntity(mc2.player, mc2.player.getGameProfile().name(), 20.0F, true);
            this.fakePlayer.spawned = true;
            this.fakePlayer.targeted = true;
            this.fakePlayer.addEntity();
         }

         this.holdingPackets = BlinkUtils.startBlink();
         this.releaseTimer.reset();
      }
   }

   @Override
   public void onDisable() {
      this.jumpCooldownSet = false;
      this.performActionAlt();
      this.performActionImpl();
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.jumpCooldownSet = false;
      this.performActionAlt();
      this.performActionImpl();
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (mc2.player != null
         && this.mode.matches("CubeZoom")
         && directionEvent.getDirection() == TransferOrigin.SEND
         && this.fakePlayer != null
         && this.releaseTimer.hasTimeElapsed(((Number)this.releaseDelay.getValue()).intValue())) {
         this.handlePacket(directionEvent.getPacket());
      }
   }

   @EventTarget
   public void onX(XEvent xevent) {
      this.setInfoText(this.mode.getDisplayTextEx());
      if (mc2.player != null) {
         if (this.holdingPackets && !BlinkUtils.blinking) {
            this.holdingPackets = false;
         }

         if (this.mode.matches("Vanilla")) {
            this.initPostRunnable();
         } else if (this.mode.matches("CubeZoom")) {
            if (!MovementUtils.isValid()) {
               this.performActionAlt();
               return;
            }

            this.initPostRunnable();
            if (this.releaseTimer.hasTimeElapsed(((Number)this.releaseDelay.getValue()).intValue())) {
               if (this.holdingPackets) {
                  BlinkUtils.releaseAll();
               } else {
                  this.holdingPackets = BlinkUtils.startBlink();
               }

               this.releaseTimer.reset();
               if (this.fakePlayer != null) {
                  this.fakePlayer.setPos(mc2.player.position());
                  this.fakePlayer.setYRot(mc2.player.getYRot());
                  this.fakePlayer.setXRot(mc2.player.getXRot());
               }
            }
         }
      }
   }

   private void initPostRunnable() {
      if (MovementUtils.isValid()) {
         double[] doubleList = MovementUtils.getDoubleList(((Number)this.horizontal.getValue()).floatValue());
         mc2.player.setDeltaMovement(doubleList[0], 0.0, doubleList[1]);
      } else {
         mc2.player.setDeltaMovement(Vec3.ZERO);
      }

      if (mc2.options.keyJump.isDown()) {
         mc2.player.setDeltaMovement(mc2.player.getDeltaMovement().add(0.0, ((Number)this.vertical.getValue()).floatValue(), 0.0));
      }

      if (mc2.options.keyShift.isDown()) {
         mc2.player.setDeltaMovement(mc2.player.getDeltaMovement().add(0.0, -((Number)this.vertical.getValue()).floatValue(), 0.0));
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (mc2.player != null) {
         if (this.mode.matches("CubeZoom")) {
            if (mc2.isLocalServer()) {
               this.setEnabled(false);
               return;
            }

            if (mc2.player.onGround() || MovementUtils.isValid()) {
               this.idleTimer.reset();
            } else if (this.idleTimer.hasTimeElapsed(n)) {
               if (mc2.gui != null) {
                  mc2.gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(Component.literal("想死号?!")));
               }

               this.setEnabled(false);
            }
         } else if (this.mode.matches("Cubecraft") && !mc2.player.onGround()) {
            double d = mc2.player.isShiftKeyDown() ? -0.4 : (mc2.player.input.keyPresses.jump() ? 0.42 : 0.2);
            Vec3 vec = new Vec3(mc2.player.getDeltaMovement().x, d, mc2.player.getDeltaMovement().z);
            double d2 = (float)(RandomUtils.RAND.nextDouble() * (this.speed.getMax() - this.speed.getMin()) + this.speed.getMin());
            mc2.player.setDeltaMovement(this.computePosition(vec, d2));
            if (!this.jumpCooldownSet) {
               MovementUtils.setCount(6);
               this.jumpCooldownSet = true;
            }
         }
      }
   }

   @EventTarget
   public void onXEvent2(PlayerMoveEvent playerMoveEvent) {
      if (mc2.player != null && this.mode.matches("Cubecraft")) {
         Vec3 vec = this.computePosition(new Vec3(playerMoveEvent.getX(), playerMoveEvent.getY(), playerMoveEvent.getZ()), 1.0);
         playerMoveEvent.setX(vec.x);
         playerMoveEvent.setY(vec.y);
         playerMoveEvent.setZ(vec.z);
      }
   }

   private Vec3 computePosition(Vec3 vec, double d) {
      boolean isPressed = mc2.options.keyUp.isDown();
      boolean isPressed2 = mc2.options.keyDown.isDown();
      boolean isPressed3 = mc2.options.keyLeft.isDown();
      boolean isPressed4 = mc2.options.keyRight.isDown();
      float yaw = mc2.player.getYRot();
      if (isPressed) {
         yaw += isPressed3 ? 45.0F : (isPressed4 ? -45.0F : 0.0F);
      } else if (isPressed2) {
         yaw += 180.0F;
         yaw += isPressed3 ? -45.0F : (isPressed4 ? 45.0F : 0.0F);
      } else if (isPressed3) {
         yaw += 90.0F;
      } else if (isPressed4) {
         yaw -= 90.0F;
      }

      return MovementMathUtils.computePosition(vec, d, 1.0, isPressed || isPressed2 || isPressed3 || isPressed4, yaw);
   }

   private void handlePacket(Packet<?> packet) {
      if (packet instanceof ServerboundMovePlayerPacket playerMoveC2SPacket && (packet instanceof Pos || packet instanceof Rot || packet instanceof PosRot)) {
         this.fakePlayer.setPos(playerMoveC2SPacket.getX(this.fakePlayer.getX()), playerMoveC2SPacket.getY(this.fakePlayer.getY()), playerMoveC2SPacket.getZ(this.fakePlayer.getZ()));
         if (!(packet instanceof Pos)) {
            this.fakePlayer.setYRot(playerMoveC2SPacket.getYRot(this.fakePlayer.getYRot()));
            this.fakePlayer.setYHeadRot(this.fakePlayer.getYRot());
            this.fakePlayer.setXRot(playerMoveC2SPacket.getXRot(this.fakePlayer.getXRot()));
         }

         this.fakePlayer.setOnGround(playerMoveC2SPacket.isOnGround());
      } else if (packet instanceof ServerboundPlayerCommandPacket clientCommandC2SPacket) {
         switch (clientCommandC2SPacket.getAction()) {
            case START_SPRINTING:
               this.fakePlayer.setSprinting(true);
               break;
            case STOP_SPRINTING:
               this.fakePlayer.setSprinting(false);
               break;
            case PRESS_SHIFT_KEY:
               this.fakePlayer.setShiftKeyDown(true);
               break;
            case RELEASE_SHIFT_KEY:
               this.fakePlayer.setShiftKeyDown(false);
         }
      } else if (packet instanceof ServerboundSwingPacket handSwingC2SPacket) {
         this.fakePlayer.swing(handSwingC2SPacket.getHand());
      }
   }

   private void performActionAlt() {
      if (this.holdingPackets) {
         BlinkUtils.stopBlink();
         this.holdingPackets = false;
      }
   }

   private void performActionImpl() {
      if (this.fakePlayer != null) {
         if (this.fakePlayer.level() instanceof ClientLevel world) {
            world.removeEntity(this.fakePlayer.getId(), RemovalReason.DISCARDED);
         }

         this.fakePlayer = null;
      }
   }
}
