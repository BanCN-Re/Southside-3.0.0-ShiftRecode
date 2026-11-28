package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class IslandVisitorEntity extends RemotePlayer {
   private static final float DEFAULT_FLOAT = 0.22F;
   private static final float DEFAULT_FLOAT_VALUE = 70.0F;
   private static final float DEFAULT_FLOAT_DATA = 35.0F;
   private static final long DEFAULT_LONG = 1200L;
   private static final float DEFAULT_FLOAT_REF = 0.032F;
   private static final long DEFAULT_LONG_VALUE = 220L;
   private static final long DEFAULT_LONG_DATA = 1700L;
   private static final long DEFAULT_LONG_REF = 900L;
   private static final int DEFAULT_INT = 3;
   private static final long DEFAULT_LONG_PRIMARY = 220L;
   private static final long DEFAULT_LONG_SECONDARY = 4100L;
   private static final PlayerSkinProfile profileUtil = new PlayerSkinProfile();
   private static volatile int count = -1;
   @SerializedName("homeX")
   private final double homeX;
   @SerializedName("homeY")
   private final double homeY;
   @SerializedName("homeZ")
   private final double homeZ;
   @SerializedName("restYaw")
   private final float restYaw;
   @SerializedName("seatedSkin")
   private PlayerSkin seatedSkin;
   @SerializedName("seatedSkinTexture")
   private Identifier seatedSkinTexture;
   @SerializedName("nextTouchAt")
   private long nextTouchAt;
   @SerializedName("chewUntil")
   private long chewUntil;
   @SerializedName("heartsUntil")
   private long heartsUntil;
   @SerializedName("nextHeartAt")
   private long nextHeartAt;
   @SerializedName("damageUntil")
   private long damageUntil;
   @SerializedName("nextDamageAt")
   private long nextDamageAt;
   @SerializedName("nectarUntil")
   private long nectarUntil;
   @SerializedName("nextNectarAt")
   private long nextNectarAt;

   public IslandVisitorEntity(ClientLevel world, GameProfile gameProfile, double d, double d2, double d3, float f) {
      super(world, new GameProfile(UUID.randomUUID(), gameProfile.name()));
      this.homeX = d;
      this.homeY = d2;
      this.homeZ = d3;
      this.restYaw = f;
      this.setPos(d, d2, d3);
      this.setYRot(f);
      this.yRotO = f;
      this.yBodyRot = f;
      this.yBodyRotO = f;
      this.yHeadRot = f;
      this.yHeadRotO = f;
      this.setXRot(0.0F);
      this.xRotO = 0.0F;
      this.setNoGravity(true);
      this.setInvulnerable(true);
      this.setSilent(true);
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         this.getEntityData().set(Player.DATA_PLAYER_MODE_CUSTOMISATION, (Byte)player.getEntityData().get(Player.DATA_PLAYER_MODE_CUSTOMISATION));
      }

      count = this.getId();
   }

   public static boolean isKeyDown(int n) {
      int n2 = count;
      return n2 >= 0 && n == n2;
   }

   public PlayerSkin getSkin() {
      PlayerSkin skinTextures = profileUtil.getSkinTextures();
      if (this.seatedSkin == null || !skinTextures.body().texturePath().equals(this.seatedSkinTexture)) {
         this.seatedSkinTexture = skinTextures.body().texturePath();
         this.seatedSkin = skinTextures.model() == PlayerModelType.SLIM
            ? skinTextures
            : PlayerSkin.insecure(skinTextures.body(), skinTextures.cape(), skinTextures.elytra(), PlayerModelType.SLIM);
      }

      return this.seatedSkin;
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      this.setPos(this.homeX, this.homeY, this.homeZ);
      this.setYRot(this.restYaw);
      this.setYBodyRot(this.restYaw);
      this.yBodyRot = this.restYaw;
      this.performAction();
      long now = System.currentTimeMillis();
      if (now < this.heartsUntil && now >= this.nextHeartAt) {
         this.performActionEx();
         this.nextHeartAt = now + 220L;
      }

      if (now >= this.nextDamageAt && now < this.damageUntil) {
         this.hurtTime = 10;
         this.hurtDuration = 10;

         for (int i = 0; i < 4; i++) {
            this.performActionAlt();
         }

         this.nextDamageAt = now + 900L;
      }

      if (now < this.nectarUntil && now >= this.nextNectarAt) {
         this.performActionAlt();
         this.nextNectarAt = now + 220L;
      }
   }

   private void performAction() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && (Object)player != this) {
         Vec3 eyePos = this.getEyePosition();
         Vec3 eyePos2 = player.getEyePosition();
         double dx = eyePos2.x - eyePos.x;
         double dy = eyePos2.y - eyePos.y;
         double dz = eyePos2.z - eyePos.z;
         double dist = Math.sqrt(dx * dx + dz * dz);
         if (!(dist < 0.01) || !(Math.abs(dy) < 0.01)) {
            float f = (float)(Mth.atan2(dz, dx) * 57.29577951308232) - 90.0F;
            float f2 = (float)(-(Mth.atan2(dy, dist) * 57.29577951308232));
            float wrapped = Mth.wrapDegrees(f - this.restYaw);
            wrapped = Mth.clamp(wrapped, -70.0F, 70.0F);
            float f3 = this.restYaw + wrapped;
            float wrapped2 = Mth.wrapDegrees(f3 - this.yHeadRot);
            this.yHeadRot += wrapped2 * 0.22F;
            float clamped = Mth.clamp(f2, -35.0F, 35.0F);
            float f4 = this.getXRot() + (clamped - this.getXRot()) * 0.22F;
            long now = System.currentTimeMillis();
            if (now < this.chewUntil) {
               float f5 = Math.min(1.0F, (float)(this.chewUntil - now) / 250.0F);
               f4 += Mth.sin((float)(now % 4000L) * 0.032F) * 14.0F * f5;
            }

            this.setXRot(Mth.clamp(f4, -80.0F, 60.0F));
         }
      }
   }

   private void performActionEx() {
      if (this.level() instanceof ClientLevel world) {
         ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
         world.addParticle(
            ParticleTypes.HEART,
            this.getX() + (threadLocalRandom.nextDouble() - 0.5) * 0.35,
            this.getY() + 1.25 + threadLocalRandom.nextDouble() * 0.15,
            this.getZ() + (threadLocalRandom.nextDouble() - 0.5) * 0.35,
            0.0,
            0.02,
            0.0
         );
      }
   }

   private void performActionAlt() {
      ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
      RainDropEffect.onMouseClick(this.getX() + (threadLocalRandom.nextDouble() - 0.5) * 0.3, this.getY() + 0.78, this.getZ() + 0.15 + (threadLocalRandom.nextDouble() - 0.5) * 0.3);
   }

   public void performActionImpl() {
      if (count == this.getId()) {
         count = -1;
      }

      this.discard();
   }

   public static void performAction(IslandVisitorEntity islandVisitorEntity, Player player) {
      Level world = islandVisitorEntity.level();
      if (world != null) {
         long now = System.currentTimeMillis();
         if (now >= islandVisitorEntity.nextTouchAt) {
            islandVisitorEntity.nextTouchAt = now + 1200L;
            islandVisitorEntity.chewUntil = now + 1100L;
            islandVisitorEntity.heartsUntil = now + 1700L;
            islandVisitorEntity.nextHeartAt = now;
            islandVisitorEntity.nextDamageAt = now + 1700L;
            islandVisitorEntity.damageUntil = now + 1700L + 1800L + 500L;
            islandVisitorEntity.nextNectarAt = now + 1700L;
            islandVisitorEntity.nectarUntil = now + 4100L;
            world.playSound(player, islandVisitorEntity.getX(), islandVisitorEntity.getY() + 0.8, islandVisitorEntity.getZ(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.02F);
            CustomParticleRenderer.performAction(islandVisitorEntity.getSkin().body().texturePath(), islandVisitorEntity.getX(), islandVisitorEntity.getY() + 0.75, islandVisitorEntity.getZ() + 0.1);
            Southside.LOGGER.info("The menu visitor was touched by {}", player.getName().getString());
         }
      }
   }
}
