package dev.southside.patch.hooks;

import dev.southside.Southside;
import dev.southside.event.Stage;
import dev.southside.event.events.BlockStateEvent;
import dev.southside.event.events.ClientPlayerEntityEvent;
import dev.southside.event.events.EntityGlowEvent;
import dev.southside.event.events.FovMultiplierEvent;
import dev.southside.event.events.JumpYawEvent;
import dev.southside.event.events.PlayerEntityEvent;
import dev.southside.event.events.PlayerMoveEvent;
import dev.southside.event.events.PlayerPreMoveEvent;
import dev.southside.event.events.SlowDownEvent;
import dev.southside.event.events.SprintingEvent;
import dev.southside.event.events.XEvent;
import dev.southside.event.events.YawEvent;
import dev.southside.module.impl.combat.HitBox;
import dev.southside.module.impl.combat.KillAura;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.module.impl.movement.KeepSprint;
import dev.southside.module.impl.movement.NoPush;
import dev.southside.module.impl.render.Glow;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.module.impl.render.PlayerAppearance;
import dev.southside.patch.McAccess;
import dev.southside.patch.StateStore;
import dev.southside.utils.ChestOpenEvent;
import dev.southside.utils.FakePlayerEntity;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.RaytraceUtils;
import dev.southside.utils.Rotation;
import dev.southside.utils.RotationManager;
import dev.southside.utils.ServerPacketManager;
import com.mojang.authlib.GameProfile;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class EntityHooks {
   private static boolean lastMoveCancelled = false;
   private static YawEvent currentJumpEvent = null;

   private EntityHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   // ---- LocalPlayer hooks ----

   public static void sendIsSprintingIfNeeded(LocalPlayer player) {
      boolean wasSprinting = McAccess.getBoolean(LocalPlayer.class, player, "wasSprinting");
      boolean isSprinting = player.isSprinting();
      if (ready()) {
         SprintingEvent ev = new SprintingEvent(isSprinting);
         Southside.INSTANCE.getEventBus().postCancellable(ev);
         if (ev.isCancelled()) {
            return;
         }
         isSprinting = ev.isSprinting();
      }
      if (isSprinting != wasSprinting) {
         Action mode = isSprinting ? Action.START_SPRINTING : Action.STOP_SPRINTING;
         ClientPacketListener conn = McAccess.getObject(LocalPlayer.class, player, "connection");
         conn.send(new ServerboundPlayerCommandPacket(player, mode));
         McAccess.setBoolean(LocalPlayer.class, player, "wasSprinting", isSprinting);
      }
   }

   public static void sendPosition(LocalPlayer player) {
      if (!player.onGround()) {
         MovementUtils.countValue++;
         MovementUtils.countData = 0;
      } else {
         MovementUtils.countValue = 0;
         MovementUtils.countData++;
         MovementUtils.countRef = MovementUtils.countData;
      }

      sendIsSprintingIfNeeded(player);
      XEvent xevent = new XEvent(
         player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision, Stage.PRE
      );
      if (ready()) {
         Southside.INSTANCE.getEventBus().postCancellable(xevent);
      }

      float yRotLast = McAccess.getFloat(LocalPlayer.class, player, "yRotLast");
      float xRotLast = McAccess.getFloat(LocalPlayer.class, player, "xRotLast");
      double xLast = McAccess.getDouble(LocalPlayer.class, player, "xLast");
      double yLast = McAccess.getDouble(LocalPlayer.class, player, "yLast");
      double zLast = McAccess.getDouble(LocalPlayer.class, player, "zLast");
      boolean lastOnGround = McAccess.getBoolean(LocalPlayer.class, player, "lastOnGround");
      boolean lastHorizCol = McAccess.getBoolean(LocalPlayer.class, player, "lastHorizontalCollision");
      int posReminder = McAccess.getInt(LocalPlayer.class, player, "positionReminder");
      ClientPacketListener conn = McAccess.getObject(LocalPlayer.class, player, "connection");
      Minecraft mc = McAccess.getObject(LocalPlayer.class, player, "minecraft");

      float f = Disabler.normalizeYawDiff(xevent.getYaw(), yRotLast);
      boolean isControlled = McAccess.<Boolean>invoke0(LocalPlayer.class, player, "isControlledCamera");
      if (isControlled) {
         double d = xevent.getX() - xLast;
         double d2 = xevent.getY() - yLast;
         double d3 = xevent.getZ() - zLast;
         double d4 = f - yRotLast;
         double d5 = xevent.getPitch() - xRotLast;
         MovementUtils.value = Math.abs(d5);
         posReminder++;
         McAccess.setInt(LocalPlayer.class, player, "positionReminder", posReminder);

         boolean flag = Mth.lengthSquared(d, d2, d3) > Mth.square(2.0E-4)
            || posReminder >= 20
            || xevent.isForceFullPacket();
         boolean flag2 = d4 != 0.0 || d5 != 0.0 || xevent.isForceFullPacket();
         if (flag && flag2) {
            conn.send(new PosRot(xevent.getX(), xevent.getY(), xevent.getZ(), f, xevent.getPitch(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (flag) {
            conn.send(new Pos(xevent.getX(), xevent.getY(), xevent.getZ(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (flag2) {
            conn.send(new Rot(f, xevent.getPitch(), xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (lastOnGround != xevent.isOnGround() || lastHorizCol != xevent.isHorizontalCollision()) {
            conn.send(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else if (xevent.isForceGroundPacket()) {
            conn.send(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         } else {
            PacketUtils.trackMovementPacket(new StatusOnly(xevent.isOnGround(), xevent.isHorizontalCollision()));
         }

         Disabler.performActionAlt();
         if (flag) {
            McAccess.setDouble(LocalPlayer.class, player, "xLast", xevent.getX());
            McAccess.setDouble(LocalPlayer.class, player, "yLast", xevent.getY());
            McAccess.setDouble(LocalPlayer.class, player, "zLast", xevent.getZ());
            McAccess.setInt(LocalPlayer.class, player, "positionReminder", 0);
         }
         if (flag2) {
            McAccess.setFloat(LocalPlayer.class, player, "yRotLast", f);
            McAccess.setFloat(LocalPlayer.class, player, "xRotLast", xevent.getPitch());
         }
         McAccess.setBoolean(LocalPlayer.class, player, "lastOnGround", xevent.isOnGround());
         McAccess.setBoolean(LocalPlayer.class, player, "lastHorizontalCollision", xevent.isHorizontalCollision());
         if (mc != null && mc.options != null) {
            McAccess.setBoolean(LocalPlayer.class, player, "autoJumpEnabled", mc.options.autoJump().get());
         }
         if (ready()) {
            xevent.setPhase(Stage.POST);
            Southside.INSTANCE.getEventBus().postCancellable(xevent);
         }
      }
   }

   public static boolean beforeLocalPlayerSuperTick() {
      if (!ready()) return false;
      MovementUtils.countPrimary++;
      Southside.INSTANCE.getEventBus().postCancellable(new ClientPlayerEntityEvent());
      McAccess.invoke0(Minecraft.class, Minecraft.getInstance(), "handleKeybinds");
      if (MovementUtils.count > 0) {
         MovementUtils.count--;
         return true;
      }
      return false;
   }

   public static Vec3 onLocalPlayerMove(Vec3 vec) {
      lastMoveCancelled = false;
      if (!ready()) return vec;
      PlayerMoveEvent ev = new PlayerMoveEvent(vec.x, vec.y, vec.z);
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      if (ev.isCancelled()) {
         lastMoveCancelled = true;
         return new Vec3(ev.getX(), ev.getY(), ev.getZ());
      }
      return vec;
   }

   public static boolean wasLastMoveCancelled() {
      boolean v = lastMoveCancelled;
      lastMoveCancelled = false;
      return v;
   }

   public static boolean modifyIsUsingItemInModifyInput(boolean orig) {
      if (!ready()) return orig;
      SlowDownEvent ev = new SlowDownEvent();
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      return ev.isCancelled() ? false : orig;
   }

   public static HitResult redirectPick(Entity entity, double d, float f, boolean flag) {
      Minecraft mc = Minecraft.getInstance();
      if (entity != mc.player) {
         return entity.pick(d, f, flag);
      }
      Rotation cur = RotationManager.getCurrentRotation();
      if (cur == null) {
         cur = new Rotation(entity.getViewYRot(f), entity.getViewXRot(f));
      }
      Entity cameraEntity = RaytraceUtils.mc.getCameraEntity();
      if (cameraEntity == null) {
         return null;
      }
      Vec3 eye = RaytraceUtils.mc.player.getEyePosition(f);
      float f2 = Mth.cos(-cur.yaw * (float) (Math.PI / 180.0));
      float f3 = Mth.sin(-cur.yaw * (float) (Math.PI / 180.0));
      float f4 = Mth.cos(cur.pitch * (float) (Math.PI / 180.0));
      float f5 = Mth.sin(cur.pitch * (float) (Math.PI / 180.0));
      Vec3 look = new Vec3(f3 * f4, -f5, f2 * f4);
      Vec3 end = eye.add(look.x * d, look.y * d, look.z * d);
      ClipContext.Fluid fluid = flag ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
      return RaytraceUtils.mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, fluid, cameraEntity));
   }

   // ---- RemotePlayer interpolation state helpers ----

   public static void setRemoteInterpTarget(RemotePlayer remote, Vec3 pos) {
      StateStore.RemoteInterpState st = StateStore.remoteInterp(remote);
      st.lastServerPos = pos;
      StateStore.put(remote, "interpPos", pos);
      StateStore.put(remote, "targetPos", pos);
   }

   public static void onRemotePlayerInit(RemotePlayer remote) {
      StateStore.put(remote, "interpPos", Vec3.ZERO);
      StateStore.put(remote, "targetPos", Vec3.ZERO);
      StateStore.put(remote, "interpTicks", 0);
   }

   public static void onRemotePlayerInterpolateBbox(RemotePlayer remote) {
      int ticks = StateStore.get(remote, "interpTicks", 0);
      if (ticks > 0) {
         Vec3 cur = StateStore.get(remote, "interpPos", Vec3.ZERO);
         Vec3 tgt = StateStore.get(remote, "targetPos", Vec3.ZERO);
         double d = 1.0 / ticks;
         Vec3 next = new Vec3(Mth.lerp(d, cur.x, tgt.x), Mth.lerp(d, cur.y, tgt.y), Mth.lerp(d, cur.z, tgt.z));
         StateStore.put(remote, "interpPos", next);
         EntityDimensions dims = McAccess.getObject(Entity.class, remote, "dimensions");
         if (dims != null) {
            remote.setBoundingBox(dims.makeBoundingBox(next));
         }
         StateStore.put(remote, "interpTicks", ticks - 1);
      }
   }

   // ---- Entity hooks ----

   public static void onEntityMoveOrInterpolateTo(Entity self, Optional<Vec3> pos) {
      if (self instanceof RemotePlayer remote && pos != null && pos.isPresent()) {
         Vec3 target = pos.get();
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable) () -> {
                  StateStore.put(remote, "targetPos", target);
                  StateStore.put(remote, "interpTicks", 3);
               });
            }
         } else {
            StateStore.put(remote, "targetPos", target);
            StateStore.put(remote, "interpTicks", 3);
         }
      }
   }

   public static void onEntitySnapTo(Entity self) {
      if (self instanceof RemotePlayer remote) {
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable) () -> StateStore.put(remote, "interpTicks", 0));
            }
         } else {
            StateStore.put(remote, "interpTicks", 0);
         }
      }
   }

   private static Glow getGlowModule() {
      if (!ready() || Southside.INSTANCE.getModuleManager() == null) return null;
      try {
         return Southside.INSTANCE.getModuleManager().getModule(Glow.class);
      } catch (Throwable ignored) {
         return null;
      }
   }

   public static boolean shouldForceGlow(Entity self) {
      Glow g = getGlowModule();
      return g != null && g.isValidTarget(self);
   }

   public static Integer overrideGlowColor(Entity self) {
      Glow g = getGlowModule();
      if (g != null && g.isValidTarget(self)) {
         return g.computeInt(self);
      }
      return null;
   }

   public static boolean onEntityMoveHead() {
      if (!ready()) return false;
      PlayerPreMoveEvent ev = new PlayerPreMoveEvent();
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      return ev.isCancelled();
   }

   public static boolean redirectIsLocalInstanceAuthoritative(Entity entity) {
      return !(entity instanceof LocalPlayer) && entity.isLocalInstanceAuthoritative();
   }

   public static AABB overrideGetBoundingBox(Entity self) {
      if (!ready() || Southside.INSTANCE.getModuleManager() == null) return null;
      HitBox hitBox = Southside.INSTANCE.getModuleManager().getModule(HitBox.class);
      Minecraft mc = Minecraft.getInstance();
      if (hitBox != null && hitBox.isEnabled() && mc != null && mc.player != null && self.getId() != mc.player.getId()) {
         AABB bb = McAccess.getObject(Entity.class, self, "bb");
         if (bb != null) {
            return hitBox.getBox(bb);
         }
      }
      return null;
   }

   public static Vec3 redirectGetInputVector(Entity self, Vec3 vec, float speed, float yRot) {
      float yaw = yRot;
      if (ready() && self == Minecraft.getInstance().player) {
         JumpYawEvent ev = (JumpYawEvent) Southside.INSTANCE.getEventBus().postEvent(new JumpYawEvent(yRot));
         yaw = ev.getYaw();
      }
      return McAccess.invokeStatic(Entity.class, "getInputVector", new Class<?>[]{Vec3.class, float.class, float.class}, vec, speed, yaw);
   }

   public static void onMoveRelativeTail() {
      if (ready()) Southside.INSTANCE.getEventBus().postEvent(new EntityGlowEvent());
   }

   public static void wrapEntityPush(Entity target, double dx, double dy, double dz, Entity other) {
      if (ready() && Southside.INSTANCE.getModuleManager() != null) {
         NoPush noPush = Southside.INSTANCE.getModuleManager().getModule(NoPush.class);
         if (noPush != null && noPush.isEnabled()) {
            dx = 0.0;
            dz = 0.0;
         }
      }
      if (other instanceof FakePlayerEntity fp && fp.spawned) {
         dx = 0.0;
         dz = 0.0;
      }
      target.push(dx, dy, dz);
   }

   // ---- LivingEntity hooks ----

   public static int onGetSwingDurationReturn(LivingEntity self, int orig) {
      if (ready() && Southside.INSTANCE.getModuleManager() != null && self == Minecraft.getInstance().player) {
         OldHitting oh = Southside.INSTANCE.getModuleManager().getModule(OldHitting.class);
         if (oh != null && oh.isEnabled()) {
            double spd = oh.speed.getCurrentValue();
            if (spd != 0.0) {
               return (int) Math.max(1.0, orig / Math.abs(spd));
            }
         }
      }
      return orig;
   }

   public static void onJumpFromGroundHead(LivingEntity self) {
      if (ready() && Minecraft.getInstance().player != null && self == Minecraft.getInstance().player) {
         currentJumpEvent = new YawEvent(self.getYRot());
         Southside.INSTANCE.getEventBus().postEvent(currentJumpEvent);
      } else if (self == Minecraft.getInstance().player) {
         currentJumpEvent = null;
      }
   }

   public static float modifyJumpYaw(LivingEntity self, float orig) {
      if (self == Minecraft.getInstance().player && currentJumpEvent != null) {
         return currentJumpEvent.getYaw();
      }
      return orig;
   }

   public static float modifyGlidingPitch(LivingEntity self, float orig) {
      if (self == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation cur = RotationManager.getCurrentRotation();
         return cur == null ? orig : cur.pitch;
      }
      return orig;
   }

   public static Vec3 modifyGlidingDirection(LivingEntity self, Vec3 orig) {
      if (self == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation cur = RotationManager.getCurrentRotation();
         if (cur == null) return orig;
         float f = Mth.cos(-cur.yaw * (float) (Math.PI / 180.0));
         float f2 = Mth.sin(-cur.yaw * (float) (Math.PI / 180.0));
         float f3 = Mth.cos(cur.pitch * (float) (Math.PI / 180.0));
         float f4 = Mth.sin(cur.pitch * (float) (Math.PI / 180.0));
         return new Vec3(f2 * f3, -f4, f * f3);
      }
      return orig;
   }

   public static void onLivingAiStepHead(LivingEntity self) {
      VecDeltaCodec snap = StateStore.get(self, "trackedPosSnap", null);
      if (snap == null) {
         snap = new VecDeltaCodec();
         StateStore.put(self, "trackedPosSnap", snap);
      }
      snap.setBase(self.getPositionCodec().getBase());
      boolean wasDesyncing = StateStore.get(self, "wasDesyncing", false);
      int remTicks = StateStore.get(self, "remInterpTicks", 0);
      if (ServerPacketManager.active && !wasDesyncing) {
         remTicks = self.getInterpolation().hasActiveInterpolation() ? 3 : 0;
      }
      if (ServerPacketManager.active && remTicks > 0) {
         remTicks--;
      }
      StateStore.put(self, "remInterpTicks", remTicks);
      StateStore.put(self, "wasDesyncing", ServerPacketManager.active);
   }

   public static float modifyLivingYaw(LivingEntity self, float orig) {
      if (self != Minecraft.getInstance().player) return orig;
      Rotation cur = RotationManager.getCurrentRotation();
      return cur == null ? orig : cur.yaw;
   }

   // ---- Player hooks ----

   public static boolean isOldHittingEnabled() {
      if (!ready() || Southside.INSTANCE.getModuleManager() == null) return false;
      OldHitting oh = Southside.INSTANCE.getModuleManager().getModule(OldHitting.class);
      return oh != null && oh.isEnabled();
   }

   public static boolean onPlayerTickHead() {
      if (!ready()) return false;
      PlayerEntityEvent ev = new PlayerEntityEvent();
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      return ev.isCancelled();
   }

   public static float modifyAttackYaw(Player self, float orig) {
      if (self == Minecraft.getInstance().player && RotationManager.isValid()) {
         Rotation cur = RotationManager.getCurrentRotation();
         return cur == null ? orig : cur.yaw;
      }
      return orig;
   }

   public static void wrapAttackSetDeltaMovement(Player self, Vec3 vec) {
      if (self == Minecraft.getInstance().player && KeepSprint.canKeepSprint()) {
         return;
      }
      self.setDeltaMovement(vec);
   }

   public static void wrapAttackSetSprinting(Player self, boolean flag) {
      if (self == Minecraft.getInstance().player) {
         if (KeepSprint.canKeepSprint()) {
            if (!flag) return;
         }
         if (KillAura.keepSprint != null && KillAura.keepSprint.getValue()) {
            flag = true;
         }
      }
      self.setSprinting(flag);
   }

   // ---- AbstractClientPlayer FOV hook ----

   public static float onGetFovModifierReturn(float orig) {
      if (!ready()) return orig;
      FovMultiplierEvent ev = new FovMultiplierEvent(orig);
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      return ev.getFovMultiplier();
   }

   // ---- PlayerInfo skin hooks ----

   private static boolean shouldUseDefaultSkins() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && !mc.isLocalServer() && mc.level != null && mc.gui != null) {
         PlayerTabOverlay tab = mc.gui.getTabList();
         if (tab == null) return false;
         Component header = McAccess.getObject(PlayerTabOverlay.class, tab, "header");
         return header != null && header.getString().toLowerCase(Locale.ROOT).contains("布吉岛");
      }
      return false;
   }

   public static PlayerSkin onGetSkinReturn(PlayerInfo self, PlayerSkin orig) {
      Minecraft mc = Minecraft.getInstance();
      if (!ready() || Southside.INSTANCE.getModuleManager() == null || mc == null || mc.player == null || orig == null) {
         return orig;
      }
      PlayerAppearance pa = Southside.INSTANCE.getModuleManager().getModule(PlayerAppearance.class);
      if (pa != null && pa.isEnabled() && self.getProfile().id().equals(mc.player.getGameProfile().id()) && pa.getCapeTexture() != null) {
         ClientAsset.Texture body = pa.playerSkin.getValue()
            ? new ClientAsset.ResourceTexture(pa.getSkinTexture(), pa.getSkinTexture())
            : orig.body();
         ClientAsset.Texture cape = pa.clientCape.getValue()
            ? new ClientAsset.ResourceTexture(pa.getCapeTexture(), pa.getCapeTexture())
            : orig.cape();
         ClientAsset.Texture elytra = pa.clientCape.getValue()
            ? new ClientAsset.ResourceTexture(pa.getCapeTexture(), pa.getCapeTexture())
            : orig.elytra();
         PlayerModelType model = pa.playerSkin.getValue() ? PlayerModelType.SLIM : orig.model();
         return new PlayerSkin(body, cape, elytra, model, orig.secure());
      }
      return orig;
   }

   public static Supplier<PlayerSkin> onCreateSkinLookupHead(GameProfile profile) {
      if (shouldUseDefaultSkins()) {
         PlayerSkin def = DefaultPlayerSkin.get(profile);
         return () -> def;
      }
      return null;
   }

   // ---- WebBlock, Item, ChestBlockEntity hooks ----

   public static boolean onWebEntityInsideHead(BlockState state, Level world, BlockPos pos, Entity entity) {
      if (!ready()) return false;
      BlockStateEvent ev = new BlockStateEvent(state, world, pos, entity);
      Southside.INSTANCE.getEventBus().postCancellableEvent(ev);
      return ev.isCancelled();
   }

   public static float modifyItemRaycastYaw(float orig, Player player) {
      if (player == Minecraft.getInstance().player && RotationManager.getCurrentRotation() != null) {
         return RotationManager.getCurrentRotation().yaw;
      }
      return orig;
   }

   public static float modifyItemRaycastPitch(float orig, Player player) {
      if (player == Minecraft.getInstance().player && RotationManager.getCurrentRotation() != null) {
         return RotationManager.getCurrentRotation().pitch;
      }
      return orig;
   }

   public static void onChestStartOpenHead(ChestBlockEntity self, ContainerUser user) {
      if (ready() && user instanceof Player player) {
         Southside.INSTANCE.getEventBus().postEvent(new ChestOpenEvent(player, self.getBlockPos()));
      }
   }
}
