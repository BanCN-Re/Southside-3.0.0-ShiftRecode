package dev.southside.module.impl.player;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.NumberValue;
import dev.southside.utils.FakePlayerEntity;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public class Blink extends Module {
   @SerializedName("maxPackets")
   public final NumberValue maxPackets = new NumberValue("Max Packets", 1, 1, 200, 1);
   public static final BooleanValue slowRelease = new BooleanValue("Slow Release", false);
   @SerializedName("ignoreKeepAlive")
   public final BooleanValue ignoreKeepAlive = new BooleanValue("Ignore KeepAlive", false);
   @SerializedName("antiAim")
   public final BooleanValue antiAim = new BooleanValue("Anti Aim", true);
   @SerializedName("arrow")
   public final BooleanValue arrow = new BooleanValue("Arrow", true);
   @SerializedName("projectile")
   public final BooleanValue projectile = new BooleanValue("Projectile", true);
   @SerializedName("tnt")
   public final BooleanValue tnt = new BooleanValue("TNT", true);
   @SerializedName("player")
   public final BooleanValue player = new BooleanValue("Player", true);
   @SerializedName("packetGroups")
   private final LinkedList<List<Packet<?>>> packetGroups = new LinkedList<>();
   @SerializedName("positionHistory")
   private final List<Vec3> positionHistory = new ArrayList<>();
   @SerializedName("fakePlayer")
   private FakePlayerEntity fakePlayer;
   @SerializedName("bufferedTicks")
   private int bufferedTicks;

   public Blink() {
      super(Category.Player, "Blink", "666开瞬移了。。");
   }

   @Override
   public void onEnable() {
      if (mc2.player != null && mc2.level != null) {
         this.packetGroups.clear();
         this.packetGroups.add(new ArrayList<>());
         mc2.player.getAbilities().mayBuild = true;
         mc2.player.onGameModeChanged(GameType.SURVIVAL);
         this.fakePlayer = new FakePlayerEntity(mc2.player, mc2.player.getGameProfile().name(), 20.0F, true);
         this.fakePlayer.spawned = true;
         this.fakePlayer.targeted = true;
         this.fakePlayer.addEntity();
         this.bufferedTicks = 0;
         this.positionHistory.add(mc2.player.position());
         super.onEnable();
      } else {
         this.setEnabled(false);
      }
   }

   @Override
   public void onDisable() {
      while (!this.packetGroups.isEmpty()) {
         this.performActionAlt();
      }

      this.positionHistory.clear();
      this.bufferedTicks = 0;
      if (this.fakePlayer != null) {
         if (mc2.level != null) {
            mc2.level.removeEntity(this.fakePlayer.getId(), RemovalReason.DISCARDED);
         }

         this.fakePlayer = null;
      }

      super.onDisable();
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.getDirection() == TransferOrigin.SEND && (!(Boolean)this.ignoreKeepAlive.getValue() || !(directionEvent.getPacket() instanceof ServerboundKeepAlivePacket))) {
         if (this.packetGroups.isEmpty()) {
            this.packetGroups.add(new ArrayList<>());
         }

         this.packetGroups.getLast().add(directionEvent.getPacket());
         directionEvent.setCancelled(true);
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (mc2.player != null && mc2.level != null) {
         this.bufferedTicks++;
         this.packetGroups.add(new ArrayList<>());
         this.positionHistory.add(mc2.player.position());
         if (this.packetGroups.size() >= ((Number)this.maxPackets.getValue()).intValue() || this.bufferedTicks % 10 == 0 && (Boolean)slowRelease.getValue()) {
            this.performActionAlt();
         }

         if ((Boolean)this.antiAim.getValue()) {
            while (this.packetGroups.size() >= 3 && this.poll()) {
               this.performActionAlt();
            }
         }
      } else {
         this.setEnabled(false);
      }
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      this.setEnabled(false);
   }

   private void performActionAlt() {
      if (!this.packetGroups.isEmpty()) {
         for (Packet packet : this.packetGroups.removeFirst()) {
            PacketUtils.sendPacketDirect(packet);
            this.handlePacket(packet);
         }

         if (!this.positionHistory.isEmpty()) {
            this.positionHistory.removeFirst();
         }
      }
   }

   private boolean poll() {
      if (this.positionHistory.isEmpty()) {
         return false;
      }

      for (Entity entity : mc2.level.entitiesForRendering()) {
         if (this.isValidTarget(entity) && this.isValidTargetEx(entity)) {
            return true;
         }
      }

      return false;
   }

   private boolean isValidTarget(Entity entity) {
      return (Boolean)this.arrow.getValue() && entity instanceof Arrow arrowEntity && !dev.southside.patch.McAccess.isArrowInGround(arrowEntity)
         || (Boolean)this.projectile.getValue() && (entity instanceof Snowball || entity instanceof ThrownEgg)
         || (Boolean)this.tnt.getValue() && entity instanceof PrimedTnt
         || (Boolean)this.player.getValue()
            && entity instanceof Player
            && this.fakePlayer != null
            && entity.getId() != this.fakePlayer.getId()
            && entity.getId() != mc2.player.getId();
   }

   private boolean isValidTargetEx(Entity entity) {
      if (entity instanceof Projectile projectileEntity) {
         return this.isBlockVisible(projectileEntity);
      } else {
         Vec3 first = this.positionHistory.getFirst();
         return entity instanceof PrimedTnt tntEntity
            ? tntEntity.distanceToSqr(first) <= 30.0 && tntEntity.getFuse() <= 10
            : entity instanceof Player player2 && player2.distanceToSqr(first) <= 25.0 && !player2.getUUID().equals(mc2.player.getUUID());
      }
   }

   private boolean isBlockVisible(Projectile projectileEntity) {
      double d = 1.2F;
      double d2 = 0.05F;
      if (!(projectileEntity instanceof Arrow) && (projectileEntity instanceof Snowball || projectileEntity instanceof ThrownEgg)) {
         d = 0.25;
         d2 = 1.2F;
      }

      double x = projectileEntity.getX();
      double y = projectileEntity.getY();
      double z = projectileEntity.getZ();
      double x2 = projectileEntity.getDeltaMovement().x;
      double y2 = projectileEntity.getDeltaMovement().y;
      double z2 = projectileEntity.getDeltaMovement().z;
      int n = 0;
      int size = this.positionHistory.size();

      for (int i = 0; y > -60.0 && i < this.positionHistory.size() && n < this.positionHistory.size(); i++) {
         Vec3 vec = new Vec3(x, y, z);
         Vec3 vec2 = new Vec3(x + x2, y + y2, z + z2);
         BlockHitResult hitResult = mc2.level.clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.NONE, mc2.player));
         if (hitResult != null && hitResult.getType() == Type.BLOCK) {
            return false;
         }

         AABB box = new AABB(x - d, y - d, z - d, x + d, y + d, z + d);
         Vec3 vec3 = this.positionHistory.get(n);
         float f = 2.2F;
         float f2 = 0.6F;
         AABB box2 = new AABB(vec3.x - f2, vec3.y - f / 2.0F, vec3.z - f2, vec3.x + f2, vec3.y + f, vec3.z + f2);
         if (box.intersects(box2)) {
            return true;
         }

         x += x2;
         y += y2;
         z += z2;
         BlockPos pos = new BlockPos((int)x, (int)y, (int)z);
         double d3 = mc2.level.getBlockState(pos).getBlock().defaultBlockState().liquid() ? 0.6 : 0.99F;
         x2 *= d3;
         y2 *= d3;
         z2 *= d3;
         y2 -= d2;
         size++;
         n += getReleaseSpeedModifier(i + 1, size - n);
      }

      return false;
   }

   private static int getReleaseSpeedModifier(int n, int n2) {
      return n2 < 195 && (!slowRelease.getValue() || n % 10 != 0) ? 0 : 1;
   }

   private void handlePacket(Packet<?> packet) {
      if (this.fakePlayer != null) {
         if (packet instanceof Pos positionAndOnGround) {
            this.fakePlayer.setPos(dev.southside.patch.McAccess.getMoveX(positionAndOnGround), dev.southside.patch.McAccess.getMoveY(positionAndOnGround), dev.southside.patch.McAccess.getMoveZ(positionAndOnGround));
            this.fakePlayer.setOnGround(positionAndOnGround.isOnGround());
         } else if (packet instanceof Rot lookAndOnGround) {
            this.fakePlayer.setYHeadRot(lookAndOnGround.getYRot(this.fakePlayer.getYRot()));
            this.fakePlayer.setYRot(lookAndOnGround.getYRot(this.fakePlayer.getYRot()));
            this.fakePlayer.setXRot(dev.southside.patch.McAccess.getMoveXRot(lookAndOnGround));
            this.fakePlayer.setOnGround(lookAndOnGround.isOnGround());
         } else if (packet instanceof PosRot full) {
            this.fakePlayer.setPos(dev.southside.patch.McAccess.getMoveX(full), dev.southside.patch.McAccess.getMoveY(full), dev.southside.patch.McAccess.getMoveZ(full));
            this.fakePlayer.setYRot(dev.southside.patch.McAccess.getMoveYRot(full));
            this.fakePlayer.setYHeadRot(full.getYRot(this.fakePlayer.getYRot()));
            this.fakePlayer.setXRot(dev.southside.patch.McAccess.getMoveXRot(full));
            this.fakePlayer.setOnGround(full.isOnGround());
         } else if (packet instanceof ServerboundPlayerCommandPacket clientCommandC2SPacket) {
            switch (clientCommandC2SPacket.getAction()) {
               case START_SPRINTING:
                  this.fakePlayer.setSprinting(true);
                  break;
               case STOP_SPRINTING:
                  this.fakePlayer.setSprinting(false);
                  break;
            }
         } else if (packet instanceof net.minecraft.network.protocol.game.ServerboundPlayerInputPacket inputPacket) {
            this.fakePlayer.setShiftKeyDown(inputPacket.input().shift());
         } else if (packet instanceof ServerboundSwingPacket handSwingC2SPacket) {
            this.fakePlayer.swing(handSwingC2SPacket.getHand());
         }
      }
   }
}
