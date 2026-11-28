package dev.southside.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.SlowDownEvent;
import dev.southside.event.events.SprintingEvent;
import dev.southside.event.events.XEvent;
import dev.southside.event.events.PlayerMoveEvent;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.utils.PacketUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.MovementUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class MixinClientPlayerEntity extends Player {
   @Shadow
   public int positionReminder;
   @Shadow
   public double xLast;
   @Shadow
   public double yLast;
   @Shadow
   public double zLast;
   @Shadow
   public float yRotLast;
   @Shadow
   public float xRotLast;
   @Shadow
   public boolean lastOnGround;
   @Shadow
   public boolean wasSprinting;
   @Shadow
   private boolean autoJumpEnabled = true;
   @Shadow
   @Final
   public ClientPacketListener connection;
   @Shadow
   @Final
   protected Minecraft minecraft;
   @Shadow
   private boolean lastHorizontalCollision;
   private static final int POSITION_PACKET_INTERVAL_TICKS = 20;

   @Shadow
   public abstract boolean isShiftKeyDown();

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   private void sendPosition() {
      if (!this.onGround()) {
         MovementUtils.countValue++;
         MovementUtils.countData = 0;
      } else {
         MovementUtils.countValue = 0;
         MovementUtils.countData++;
         MovementUtils.countRef = MovementUtils.countData;
      }

      this.sendIsSprintingIfNeeded();
      XEvent xevent = new XEvent(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot(), this.onGround(), this.horizontalCollision, Stage.PRE);
      Southside.INSTANCE.getEventBus().postCancellable(xevent);
      float f = Disabler.normalizeYawDiff(xevent.getYaw(), this.yRotLast);
      if (this.isControlledCamera()) {
         double d = xevent.getX() - this.xLast;
         double d2 = xevent.getY() - this.yLast;
         double d3 = xevent.getZ() - this.zLast;
         double d4 = f - this.yRotLast;
         double d5 = xevent.getPitch() - this.xRotLast;
         MovementUtils.value = Math.abs(d5);
         this.positionReminder++;
         boolean flag = Mth.lengthSquared(d, d2, d3) > Mth.square(2.0E-4)
            || this.positionReminder >= 20
            || xevent.isForceFullPacket();
         boolean flag2 = d4 != 0.0 || d5 != 0.0 || xevent.isForceFullPacket();
         if (flag && flag2) {
            this.connection
               .send(new PosRot(xevent.getX(), xevent.getY(), xevent.getZ(), f, xevent.getPitch(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (flag) {
            this.connection.send(new Pos(xevent.getX(), xevent.getY(), xevent.getZ(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (flag2) {
            this.connection.send(new Rot(f, xevent.getPitch(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (this.lastOnGround != xevent.isOnGround() || this.lastHorizontalCollision != xevent.isHorizontalCollision()) {
            this.connection.send(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (xevent.isForceGroundPacket()) {
            this.connection.send(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else {
            PacketUtils.trackMovementPacket(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         }

         Disabler.performActionAlt();
         if (flag) {
            this.xLast = xevent.getX();
            this.yLast = xevent.getY();
            this.zLast = xevent.getZ();
            this.positionReminder = 0;
         }

         if (flag2) {
            this.yRotLast = f;
            this.xRotLast = xevent.getPitch();
         }

         this.lastOnGround = xevent.isOnGround();
         this.lastHorizontalCollision = xevent.isHorizontalCollision();
         this.autoJumpEnabled = (Boolean)(Object)this.minecraft.options.autoJump().get();
         xevent.setPhase(Stage.POST);
         Southside.INSTANCE.getEventBus().postCancellable(xevent);
      }
   }

   @Inject(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;tick()V", shift = Shift.BEFORE, ordinal = 0),
      cancellable = true
   )
   private void onTickInvoke(CallbackInfo ci) {
      MovementUtils.countPrimary++;
      ClientPlayerEntityEvent clientPlayerEntityEvent = new ClientPlayerEntityEvent();
      Southside.INSTANCE.getEventBus().postCancellable(clientPlayerEntityEvent);
      Minecraft.getInstance().handleKeybinds();
      if (MovementUtils.count > 0) {
         MovementUtils.count--;
         ci.cancel();
      }
   }

   @Inject(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/AbstractClientPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
      ),
      cancellable = true
   )
   public void onMoveInvoke(MoverType movementType, Vec3 vec, CallbackInfo ci) {
      PlayerMoveEvent playerMoveEvent = new PlayerMoveEvent(vec.x, vec.y, vec.z);
      Southside.INSTANCE.getEventBus().postCancellable(playerMoveEvent);
      if (playerMoveEvent.isCancelled()) {
         super.move(movementType, new Vec3(playerMoveEvent.getX(), playerMoveEvent.getY(), playerMoveEvent.getZ()));
         ci.cancel();
      }
   }

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   private void sendIsSprintingIfNeeded() {
      SprintingEvent sprintingEvent = new SprintingEvent(this.isSprinting());
      Southside.INSTANCE.getEventBus().postCancellable(sprintingEvent);
      if (!sprintingEvent.isCancelled()) {
         boolean isSprinting = sprintingEvent.isSprinting();
         if (isSprinting != this.wasSprinting) {
            Action mode = isSprinting ? Action.START_SPRINTING : Action.STOP_SPRINTING;
            this.connection.send(new ServerboundPlayerCommandPacket(this, mode));
            this.wasSprinting = isSprinting;
         }
      }
   }

   public MixinClientPlayerEntity(Level world, GameProfile gameProfile) {
      super(world, gameProfile);
   }

   @ModifyExpressionValue(
      method = "modifyInput(Lnet/minecraft/world/phys/Vec2;)Lnet/minecraft/world/phys/Vec2;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z")
   )
   private boolean modifyTickMovement(boolean flag) {
      SlowDownEvent slowDownEvent = new SlowDownEvent();
      Southside.INSTANCE.getEventBus().postCancellable(slowDownEvent);
      return slowDownEvent.isCancelled() ? false : flag;
   }

   @Shadow
   protected abstract boolean isControlledCamera();

   @org.spongepowered.asm.mixin.injection.Redirect(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;pick(DFZ)Lnet/minecraft/world/phys/HitResult;")
   )
   private static net.minecraft.world.phys.HitResult redirectFindCrosshairTarget(net.minecraft.world.entity.Entity entity, double d, float f, boolean flag) {
      Minecraft mc = Minecraft.getInstance();
      if (entity != mc.player) {
         return entity.pick(d, f, flag);
      }

      dev.southside.utils.Rotation currentRotation = dev.southside.utils.RotationManager.getCurrentRotation();
      if (currentRotation == null) {
         currentRotation = new dev.southside.utils.Rotation(entity.getViewYRot(f), entity.getViewXRot(f));
      }

      net.minecraft.world.entity.Entity cameraEntity = dev.southside.utils.RaytraceUtils.mc.cameraEntity;
      if (cameraEntity == null) {
         return null;
      }

      Vec3 cameraPosVec = dev.southside.utils.RaytraceUtils.mc.player.getEyePosition(f);
      float f2 = Mth.cos(-currentRotation.yaw * (float) (Math.PI / 180.0));
      float f3 = Mth.sin(-currentRotation.yaw * (float) (Math.PI / 180.0));
      float f4 = Mth.cos(currentRotation.pitch * (float) (Math.PI / 180.0));
      float f5 = Mth.sin(currentRotation.pitch * (float) (Math.PI / 180.0));
      Vec3 vec = new Vec3(f3 * f4, -f5, f2 * f4);
      Vec3 vec2 = cameraPosVec.add(vec.x * d, vec.y * d, vec.z * d);
      net.minecraft.world.level.ClipContext.Fluid fluidHandling = flag ? net.minecraft.world.level.ClipContext.Fluid.ANY : net.minecraft.world.level.ClipContext.Fluid.NONE;
      return dev.southside.utils.RaytraceUtils.mc.level.clip(new net.minecraft.world.level.ClipContext(cameraPosVec, vec2, net.minecraft.world.level.ClipContext.Block.OUTLINE, fluidHandling, cameraEntity));
   }
}
