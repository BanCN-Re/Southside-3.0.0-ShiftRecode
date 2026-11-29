package dev.southside.utils;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public class RaytraceUtils implements IMinecraft {
   public static BlockHitResult raycast(double d, Rotation rotation, boolean flag, float f) {
      Entity cameraEntity = dev.southside.patch.McAccess.getCameraEntity(mc);
      if (cameraEntity != null && mc.player != null && mc.level != null) {
         Vec3 cameraPosVec = mc.player.getEyePosition(f);
         Vec3 vec = computePosition(rotation.pitch, rotation.yaw);
         Vec3 vec2 = cameraPosVec.add(vec.x * d, vec.y * d, vec.z * d);
         return mc.level.clip(new ClipContext(cameraPosVec, vec2, Block.OUTLINE, flag ? Fluid.ANY : Fluid.NONE, cameraEntity));
      } else {
         return null;
      }
   }

   public static boolean isBlockVisible(Level world, Player player, Rotation rotation, Direction direction, BlockPos pos, boolean flag) {
      Vec3 cameraPosVec = player.getEyePosition(1.0F);
      float pitch = rotation.getPitch();
      float yaw = rotation.getYaw();
      float f = (float)Math.toRadians(-yaw - 180.0F);
      float f2 = (float)Math.toRadians(-pitch);
      float f3 = Mth.cos(f2) * Mth.sin(f);
      float f4 = Mth.sin(f2);
      float f5 = Mth.cos(f2) * Mth.cos(f);
      Vec3 dir = new Vec3(f3, f4, f5).normalize();
      Vec3 vec = cameraPosVec.add(dir.scale(4.5));
      BlockHitResult hitResult = world.clip(new ClipContext(cameraPosVec, vec, Block.OUTLINE, Fluid.NONE, player));
      if (hitResult == null || hitResult.getType() != Type.BLOCK) {
         return false;
      } else {
         return !hitResult.getBlockPos().equals(pos) ? false : !flag || hitResult.getDirection().equals(direction);
      }
   }

   public static HitResult raycast(Rotation rotation, double d, float f, Entity entity, boolean flag, float f2, float f3) {
      if (entity != null && mc.level != null) {
         float pitch = rotation.getPitch();
         float yaw = rotation.getYaw();
         Vec3 cameraPosVec = entity.getEyePosition(f3);
         float f4 = yaw * (float) (Math.PI / 180.0);
         float f5 = -pitch * (float) (Math.PI / 180.0);
         float f6 = Mth.cos(f5);
         float f7 = Mth.sin(f5);
         float f8 = Mth.cos(f4);
         float f9 = Mth.sin(f4);
         Vec3 vec = new Vec3(f7 * f8, -f9, f6 * f8);
         Vec3 vec2 = cameraPosVec.add(vec.x * d, vec.y * d, vec.z * d);
         HitResult hitResult = entity.level().clip(new ClipContext(cameraPosVec, vec2, Block.OUTLINE, Fluid.NONE, entity));
         double d2 = d;
         Vec3 cameraPosVec2 = entity.getEyePosition(f3);
         if (hitResult != null && hitResult.getType() == Type.BLOCK && !flag) {
            d2 = hitResult.getLocation().distanceTo(cameraPosVec2);
         }

         float yaw2 = rotation.getYaw();
         float pitch2 = rotation.getPitch();
         float f10 = yaw2 * (float) (Math.PI / 180.0);
         float f11 = -pitch2 * (float) (Math.PI / 180.0);
         float f12 = Mth.cos(f11);
         float f13 = Mth.sin(f11);
         float f14 = Mth.cos(f10);
         float f15 = Mth.sin(f10);
         Vec3 vec3 = new Vec3(f13 * f14, -f15, f12 * f14);
         Vec3 vec4 = cameraPosVec2.add(vec3.x * d, vec3.y * d, vec3.z * d);
         Entity entity2 = null;
         Vec3 vec5 = null;
         List otherEntities = mc.level
            .getEntities(
               entity,
               entity.getBoundingBox().expandTowards(vec3.x * d, vec3.y * d, vec3.z * d).inflate(1.0),
               EntitySelector.NO_CREATIVE_OR_SPECTATOR.and(Entity::isPickable)
            );
         double d3 = d2;

         for (Object obj : otherEntities) {
            Entity entity3 = (Entity)obj;
            if (!entity3.getUUID().equals(mc.player.getUUID())) {
               float f16 = entity3.getPickRadius() + f;
               AABB box = entity3.getBoundingBox().inflate(f16);
               if (f2 != 0.0F) {
                  box = box.move((entity3.getX() - entity3.xo) * f2, (entity3.getY() - entity3.yo) * f2, (entity3.getZ() - entity3.zo) * f2);
               }

               Optional hitResult2 = box.clip(cameraPosVec2, vec4);
               BlockHitResult hitResult3 = null;
               if (hitResult2.isPresent()) {
                  Vec3 vec6 = (Vec3)hitResult2.get();
                  hitResult3 = new BlockHitResult(vec6, Direction.getApproximateNearest(vec3.x, vec3.y, vec3.z), BlockPos.containing(vec6), false);
               }

               if (box.contains(cameraPosVec2)) {
                  if (d3 >= 0.0) {
                     entity2 = entity3;
                     Vec3 vec7 = hitResult3 == null ? cameraPosVec2 : hitResult3.getLocation();
                     vec5 = vec7;
                     d3 = 0.0;
                  }
               } else if (hitResult3 != null) {
                  double dist = cameraPosVec2.distanceTo(hitResult3.getLocation());
                  if (dist < d3 || d3 == 0.0) {
                     entity2 = entity3;
                     vec5 = hitResult3.getLocation();
                     d3 = dist;
                  }
               }
            }
         }

         if (entity2 != null && (d3 < d2 || hitResult == null)) {
            hitResult = new EntityHitResult(entity2, vec5);
         }

         return (HitResult)hitResult;
      } else {
         return null;
      }
   }

   public static BlockHitResult raycast(double d, Rotation rotation, BlockPos pos, BlockState state) {
      Entity cameraEntity = dev.southside.patch.McAccess.getCameraEntity(mc);
      if (cameraEntity == null) {
         return null;
      }

      Vec3 eyePos = cameraEntity.getEyePosition();
      float f = Mth.cos(-rotation.yaw * (float) (Math.PI / 180.0));
      float f2 = Mth.sin(-rotation.yaw * (float) (Math.PI / 180.0));
      float f3 = Mth.cos(rotation.pitch * (float) (Math.PI / 180.0));
      float f4 = Mth.sin(rotation.pitch * (float) (Math.PI / 180.0));
      Vec3 vec = new Vec3(f2 * f3, -f4, f * f3);
      Vec3 vec2 = eyePos.add(vec.x * d, vec.y * d, vec.z * d);
      return mc.level.clipWithInteractionOverride(eyePos, vec2, pos, state.getShape(mc.level, pos, CollisionContext.of(mc.player)), state);
   }

   public static boolean isValid(Entity entity, Entity entity2) {
      return entity2 != entity && EntitySelector.NO_SPECTATORS.test(entity2) && entity2.isPickable();
   }

   public static HitResult raycastHit(Rotation rotation, double d) {
      float f = 0.0F;
      return raycast(rotation, d, f, mc.player);
   }

   public static boolean isBlockVisible(Entity entity, Entity entity2, Rotation rotation, double d, double d2) {
      Vec3 eyePos = entity.getEyePosition();
      float f = Mth.cos(-rotation.yaw * (float) (Math.PI / 180.0));
      float f2 = Mth.sin(-rotation.yaw * (float) (Math.PI / 180.0));
      float f3 = Mth.cos(rotation.pitch * (float) (Math.PI / 180.0));
      float f4 = Mth.sin(rotation.pitch * (float) (Math.PI / 180.0));
      Vec3 vec = new Vec3(f2 * f3, -f4, f * f3);
      double d3 = d * d;
      double d4 = d2 * d2;
      Vec3 vec2 = eyePos.add(vec.x * d, vec.y * d, vec.z * d);
      AABB box = entity.getBoundingBox().expandTowards(vec.scale(d)).inflate(1.0, 1.0, 1.0);
      EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(entity, eyePos, vec2, box, entity3 -> isValidEx(entity2, entity3), d3);
      if (hitResult == null) {
         return false;
      }

      double dist = eyePos.distanceToSqr(hitResult.getLocation());
      if (dist <= d3) {
         Vec3 pos = hitResult.getLocation();
         boolean flag = mc.level.clip(new ClipContext(eyePos, pos, Block.OUTLINE, Fluid.NONE, mc.player)).getType() == Type.MISS;
         if (flag) {
            return true;
         }
      }

      return dist <= d4;
   }

   public static HitResult raycast(double x, float y, float z) {
      if (mc.player != null && mc.level != null) {
         Vec3 cameraPosVec = mc.player.getEyePosition(1.0F);
         Rotation rotation = new Rotation(y, z);
         float f = (float)Math.cos(-rotation.getYaw() * (float) (Math.PI / 180.0) - (float) Math.PI);
         float f2 = (float)Math.sin(-rotation.getYaw() * (float) (Math.PI / 180.0) - (float) Math.PI);
         float f3 = (float)(-Math.cos(-rotation.getPitch() * (float) (Math.PI / 180.0)));
         float f4 = (float)Math.sin(-rotation.getPitch() * (float) (Math.PI / 180.0));
         Vec3 vec = new Vec3(f2 * f3, f4, f * f3);
         Vec3 vec2 = cameraPosVec.add(vec.x * x, vec.y * x, vec.z * x);
         return mc.level.clip(new ClipContext(cameraPosVec, vec2, Block.OUTLINE, Fluid.NONE, mc.player));
      } else {
         return null;
      }
   }

   public static BlockHitResult raycast(Vec3 vec, Vec3 vec2) {
      BlockHitResult hitResult = mc.level.clip(new ClipContext(vec, vec2, Block.COLLIDER, Fluid.ANY, mc.player));
      return hitResult != null && hitResult.getType() == Type.BLOCK ? hitResult : null;
   }

   public static HitResult raycast(Rotation rotation, double d, float f, Entity entity) {
      if (entity != null && mc.level != null) {
         float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         Vec3 cameraPosVec = entity.getEyePosition(tickDelta);
         float f2 = (float)Math.cos(-rotation.getYaw() * (float) (Math.PI / 180.0) - (float) Math.PI);
         float f3 = (float)Math.sin(-rotation.getYaw() * (float) (Math.PI / 180.0) - (float) Math.PI);
         float f4 = (float)(-Math.cos(-rotation.getPitch() * (float) (Math.PI / 180.0)));
         float f5 = (float)Math.sin(-rotation.getPitch() * (float) (Math.PI / 180.0));
         Vec3 vec = new Vec3(f3 * f4, f5, f2 * f4);
         Vec3 vec2 = cameraPosVec.add(vec.x * d, vec.y * d, vec.z * d);
         double d2 = d + f;
         AABB box = new AABB(cameraPosVec.x - d2, cameraPosVec.y - d2, cameraPosVec.z - d2, cameraPosVec.x + d2, cameraPosVec.y + d2, cameraPosVec.z + d2);
         List entitiesByClass = mc.level.getEntitiesOfClass(Entity.class, box, entity2 -> isValid(entity, entity2));
         Entity entity3 = null;
         Vec3 vec3 = null;
         double d3 = d * d;

         for (Object obj : entitiesByClass) {
            Entity entity4 = (Entity)obj;
            AABB box2 = entity4.getBoundingBox().inflate(f);
            Optional hitResult = box2.clip(cameraPosVec, vec2);
            if (hitResult.isPresent()) {
               Vec3 vec4 = (Vec3)hitResult.get();
               double dist = cameraPosVec.distanceToSqr(vec4);
               if (dist < d3) {
                  d3 = dist;
                  entity3 = entity4;
                  vec3 = vec4;
               }
            }
         }

         return (HitResult)(entity3 != null
            ? new EntityHitResult(entity3, vec3)
            : mc.level.clip(new ClipContext(cameraPosVec, vec2, Block.OUTLINE, Fluid.NONE, entity)));
      } else {
         return null;
      }
   }

   public static boolean isValidEx(Entity entity, Entity entity2) {
      return !entity2.isSpectator() && entity2.isPickable() && entity2 == entity;
   }

   public static Vec3 computePosition(float x, float y) {
      float f = x * (float) (Math.PI / 180.0);
      float f2 = -y * (float) (Math.PI / 180.0);
      float f3 = Mth.cos(f2);
      float f4 = Mth.sin(f2);
      float f5 = Mth.cos(f);
      float f6 = Mth.sin(f);
      return new Vec3(f4 * f5, -f6, f3 * f5);
   }

   public static boolean isBlockVisible(Vec3 vec, Vec3 vec2, BlockPos pos, Direction direction, Double val) {
      BlockHitResult hitResult = mc.level.clip(new ClipContext(vec, vec2, Block.OUTLINE, Fluid.NONE, mc.player));
      if (hitResult.getType() == Type.BLOCK && (direction == null || hitResult.getDirection() == direction)) {
         return val != null && hitResult.getLocation().distanceToSqr(vec) > val * val ? false : hitResult.getBlockPos().equals(pos);
      } else {
         return false;
      }
   }

   public static boolean isValidTarget(Entity entity) {
      return !entity.isSpectator() && entity.isPickable();
   }

   @FunctionalInterface
   public interface Inner {
      boolean isValid();
   }
}
