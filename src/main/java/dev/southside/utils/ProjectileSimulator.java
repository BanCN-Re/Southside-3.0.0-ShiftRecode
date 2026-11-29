package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

public class ProjectileSimulator {
   public static final MutableBlockPos mutable = new MutableBlockPos();
   public static final Vector3d vector = new Vector3d();
   public static final Vector3d vectorValue = new Vector3d();
   @SerializedName("position")
   public final Vector3d position = new Vector3d();
   @SerializedName("velocity")
   public final Vector3d velocity = new Vector3d();
   @SerializedName("gravity")
   public double gravity;
   @SerializedName("drag")
   public double drag;
   @SerializedName("waterDrag")
   public double waterDrag;

   public Vector3d getVector3d(Vec3 vec) {
      return new Vector3d(vec.x, vec.y, vec.z);
   }

   public Vec3 computePosition(Vector3d vec) {
      return new Vec3(vec.x, vec.y, vec.z);
   }

   public boolean isValid(Entity entity, boolean flag, float f) {
      if (entity instanceof AbstractArrow persistentProjectileEntity && dev.southside.patch.McAccess.isArrowInGround(persistentProjectileEntity)) {
         return false;
      } else {
         if (entity instanceof Arrow) {
            this.updateEntity(entity, 0.05F, 0.6, f);
         } else if (entity instanceof ThrownEnderpearl || entity instanceof Snowball || entity instanceof ThrownEgg) {
            this.updateEntity(entity, 0.03, 0.8, f);
         } else if (entity instanceof ThrownTrident) {
            this.updateEntity(entity, 0.05F, 0.99, f);
         } else if (entity instanceof ThrownExperienceBottle) {
            this.updateEntity(entity, 0.07, 0.8, f);
         } else if (entity instanceof ThrowableProjectile) {
            this.updateEntity(entity, 0.05, 0.8, f);
         } else if (!(entity instanceof WitherSkull) && !(entity instanceof LargeFireball) && !(entity instanceof DragonFireball)) {
            if (!flag || !(entity instanceof PrimedTnt)) {
               return false;
            }

            this.updateEntity(entity, 0.05F, 0.8, f);
         } else {
            this.updateEntity(entity, 0.0, 0.8, f);
         }

         if (entity.isNoGravity()) {
            this.gravity = 0.0;
         }

         return true;
      }
   }

   public void updateEntity(Entity entity, double d, double d2, double d3, double d4, double d5, boolean flag, boolean flag2, float f) {
      this.position.set(this.getVector3d(entity.getPosition(f))).add(0.0, entity.getEyeHeight(entity.getPose()), 0.0);
      double interpolated = Mth.lerp(f, entity.yRotO, entity.getYRot());
      double interpolated2 = Mth.lerp(f, entity.xRotO, entity.getXRot());
      double d6;
      double d7;
      double d8;
      if (d3 == 0.0) {
         d6 = -Math.sin(interpolated * 0.017453292) * Math.cos(interpolated2 * 0.017453292);
         d7 = -Math.sin((interpolated2 + d) * 0.017453292);
         d8 = Math.cos(interpolated * 0.017453292) * Math.cos(interpolated2 * 0.017453292);
      } else {
         Vec3 oppositeRotationVector = entity.getUpVector(1.0F);
         Quaterniond quaterniond = new Quaterniond().setAngleAxis(d3, oppositeRotationVector.x, oppositeRotationVector.y, oppositeRotationVector.z);
         Vec3 rotationVec = entity.getViewVector(1.0F);
         Vector3d vec = new Vector3d(rotationVec.x, rotationVec.y, rotationVec.z);
         vec.rotate(quaterniond);
         d6 = vec.x;
         d7 = vec.y;
         d8 = vec.z;
      }

      this.velocity.set(d6, d7, d8).normalize().mul(d2);
      if (flag) {
         Vec3 velocity2 = entity.getDeltaMovement();
         double d9 = !entity.onGround() && !flag2 ? velocity2.y : 0.0;
         this.velocity.add(velocity2.x, d9, velocity2.z);
      }

      this.gravity = d4;
      this.drag = 0.99;
      this.waterDrag = d5;
   }

   public void updateEntity(Entity entity, float f) {
      double interpolated = Mth.lerp(f, entity.yRotO, entity.getYRot());
      double interpolated2 = Mth.lerp(f, entity.xRotO, entity.getXRot());
      double d = Math.cos(-interpolated * (float) (Math.PI / 180.0) - (float) Math.PI);
      double d2 = Math.sin(-interpolated * (float) (Math.PI / 180.0) - (float) Math.PI);
      double d3 = -Math.cos(-interpolated2 * (float) (Math.PI / 180.0));
      double d4 = Math.sin(-interpolated2 * (float) (Math.PI / 180.0));
      this.position.set(this.getVector3d(entity.getPosition(f))).sub(d2 * 0.3, 0.0, d * 0.3).add(0.0, entity.getEyeHeight(entity.getPose()), 0.0);
      this.velocity.set(-d2, Mth.clamp(-(d4 / d3), -5.0, 5.0), -d);
      double len = this.velocity.length();
      this.velocity.mul(0.6 / len + 0.5, 0.6 / len + 0.5, 0.6 / len + 0.5);
      this.gravity = 0.03;
      this.drag = 0.92;
      this.waterDrag = 0.0;
   }

   public boolean isValid(Entity entity, ItemStack stack, double d, boolean flag, boolean flag2, boolean flag3, float f) {
      Item item = stack.getItem();
      if (item instanceof BowItem) {
         double pullProgress = BowItem.getPowerForTime(IMinecraft.mc.player.getTicksUsingItem());
         if (pullProgress <= 0.0) {
            return false;
         }

         this.updateEntity(entity, 0.0, pullProgress * 3.0, d, 0.05F, 0.6, flag, flag3, f);
      } else if (item instanceof CrossbowItem) {
         if (!CrossbowItem.isCharged(stack)) {
            return false;
         }

         double d2 = CrossbowItem.isCharged(stack) ? 0.0 : 0.05F;
         this.updateEntity(entity, 0.0, dev.southside.patch.McAccess.getCrossbowShootingPower(ChargedProjectiles.of(stack)), d, d2, 0.6, flag, flag3, f);
      } else if (item instanceof FishingRodItem) {
         this.updateEntity(entity, f);
      } else if (item instanceof TridentItem) {
         this.updateEntity(entity, 0.0, 2.5, d, 0.05F, 0.99, flag, flag3, f);
      } else if (item instanceof SnowballItem || item instanceof EggItem || item instanceof EnderpearlItem) {
         this.updateEntity(entity, 0.0, 1.5, d, 0.03, 0.8, flag, flag3, f);
      } else if (item instanceof ExperienceBottleItem) {
         this.updateEntity(entity, -20.0, 0.7, d, 0.07, 0.8, flag, flag3, f);
      } else if (item instanceof ThrowablePotionItem) {
         this.updateEntity(entity, -20.0, 0.5, d, 0.05, 0.8, flag, flag3, f);
      } else {
         if (!flag2 || !item.equals(Items.TNT)) {
            return false;
         }

         this.updateEntity(entity, 0.0, 1.5, d, 0.05, 0.8, flag, flag3, f);
      }

      return true;
   }

   public void updateEntity(Entity entity, double d, double d2, float f) {
      this.position.set(entity.getPosition(f).toVector3f());
      Vec3 velocity2 = entity.getDeltaMovement();
      this.velocity.set(velocity2.x, velocity2.y, velocity2.z);
      this.gravity = d;
      this.drag = 0.99;
      this.waterDrag = d2;
   }

   public boolean isValid() {
      mutable.set(this.position.x, this.position.y, this.position.z);
      FluidState fluidState = IMinecraft.mc.level.getFluidState(mutable);
      return fluidState.getType() != Fluids.WATER && fluidState.getType() != Fluids.FLOWING_WATER ? false : this.position.y - (int)this.position.y <= fluidState.getOwnHeight();
   }

   public HitResult raycast() {
      Vec3 vec = this.computePosition(vectorValue);
      ClientLevel world = IMinecraft.mc.level;
      Vec3 vec2 = this.computePosition(vector);
      Fluid fluidHandling = this.waterDrag != 0.0 ? Fluid.NONE : Fluid.ANY;
      BlockHitResult hitResult = world.clip(new ClipContext(vec, vec2, Block.COLLIDER, fluidHandling, IMinecraft.mc.player));
      if (hitResult.getType() != Type.MISS) {
         vec = hitResult.getLocation();
      }

      EntityHitResult entityCollision = ProjectileUtil.getEntityHitResult(
         IMinecraft.mc.player,
         vec,
         this.computePosition(vector),
         new AABB(this.position.x, this.position.y, this.position.z, this.position.x, this.position.y, this.position.z)
            .expandTowards(IMinecraft.mc.player.getDeltaMovement())
            .inflate(1.0),
         ProjectileSimulator::isValidTarget,
         Double.MAX_VALUE
      );
      return (HitResult)(entityCollision == null ? hitResult : entityCollision);
   }

   public static boolean isValidTarget(Entity entity) {
      return !entity.isSpectator() && entity.isAlive() && entity.isPickable();
   }

   public HitResult raycastHit() {
      vectorValue.set(this.position);
      this.position.add(this.velocity);
      this.velocity.mul(this.isValid() ? this.waterDrag : this.drag);
      this.velocity.sub(0.0, this.gravity, 0.0);
      if (this.position.y < IMinecraft.mc.level.getMinY()) {
         return new MissHitResult(this.computePosition(this.position));
      }

      int n = (int)(this.position.x / 16.0);
      int n2 = (int)(this.position.z / 16.0);
      if (!IMinecraft.mc.level.getChunkSource().hasChunk(n, n2)) {
         return new MissHitResult(this.computePosition(this.position));
      }

      vector.set(this.position);
      HitResult hitResult = this.raycast();
      return hitResult.getType() == Type.MISS ? null : hitResult;
   }
}
