package dev.southside.utils;

import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.SprintingEvent;
import dev.southside.event.events.StateEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class MovementUtils implements IMinecraft {
   public static int count = 0;
   public static int countValue = 0;
   public static int countData = 0;
   public static int countRef = 0;
   public static int countPrimary = 0;
   public static int countSecondary = 0;
   public static double value = Double.MIN_VALUE;
   public static double valueValue = Double.MIN_VALUE;
   public static boolean active = false;
   public static Vec3 vector = new Vec3(0.0, 0.0, 0.0);
   public static boolean activeValue = false;
   private static int[] values;

   public static boolean isValid() {
      return mc.player != null && (mc.player.xxa != 0.0F || mc.player.zza != 0.0F);
   }

   public static int computeInt() {
      return mc.player != null && mc.player.hasEffect(MobEffects.SPEED) ? mc.player.getEffect(MobEffects.SPEED).getAmplifier() + 1 : 0;
   }

   public static Block getBlock(double x, double y, double z) {
      return mc.level.getBlockState(mc.player.blockPosition().offset((int)x, (int)y, (int)z)).getBlock();
   }

   public static boolean isValidEx() {
      return mc.options.keyUp.isDown() && !mc.options.keyDown.isDown();
   }

   public static float computeFloat(float x, float y) {
      float yaw = Minecraft.getInstance().player.getYRot();
      boolean flag = x > 0.0F;
      boolean flag2 = x < 0.0F;
      boolean flag3 = y > 0.0F;
      boolean flag4 = y < 0.0F;
      boolean flag5 = flag3 || flag4;
      boolean flag6 = flag || flag2;
      if (x != 0.0F || y != 0.0F) {
         if (flag2 && !flag5) {
            return yaw + 180.0F;
         }

         if (flag && flag4) {
            return yaw + 45.0F;
         }

         if (flag && flag3) {
            return yaw - 45.0F;
         }

         if (!flag6 && flag4) {
            return yaw + 90.0F;
         }

         if (!flag6 && flag3) {
            return yaw - 90.0F;
         }

         if (flag2 && flag4) {
            return yaw + 135.0F;
         }

         if (flag2) {
            return yaw - 135.0F;
         }
      }

      return yaw;
   }

   @EventTarget(priority = 200)
   public void onSprinting(SprintingEvent sprintingEvent) {
      if (!sprintingEvent.isSprinting()) {
         countSecondary = 0;
      } else {
         countSecondary++;
      }
   }

   public static boolean isValidAlt() {
      if (mc.player == null) {
         return false;
      }

      PlayerMoveSimulator playerMoveSimulator = new PlayerMoveSimulator(mc.player);
      playerMoveSimulator.onKeyTyped(1);
      BlockPos pos = new BlockPos((int)playerMoveSimulator.getX(), (int)(mc.player.getY() - 0.1), (int)playerMoveSimulator.getZ());
      return mc.level.getBlockState(pos).getBlock() instanceof AirBlock && playerMoveSimulator.getMotion().y < 0.0;
   }

   public static Vec3 getVector() {
      return vector;
   }

   public static float evaluate(float f) {
      float f2 = f % 360.0F;
      if (f2 >= 180.0F) {
         f2 -= 360.0F;
      }

      if (f2 < -180.0F) {
         f2 += 360.0F;
      }

      return f2;
   }

   public static double[] getDoubleList(double d) {
      float movementForward = mc.player.input.getMoveVector().y;
      float movementSideways = mc.player.input.getMoveVector().x;
      float yaw = mc.player.getYRot();
      if (movementForward != 0.0F) {
         if (movementSideways > 0.0F) {
            yaw += movementForward > 0.0F ? -45.0F : 45.0F;
         } else if (movementSideways < 0.0F) {
            yaw += movementForward > 0.0F ? 45.0F : -45.0F;
         }

         movementSideways = 0.0F;
         if (movementForward > 0.0F) {
            movementForward = 1.0F;
         } else if (movementForward < 0.0F) {
            movementForward = -1.0F;
         }
      }

      double d2 = Math.sin(Math.toRadians(yaw + 90.0F));
      double d3 = Math.cos(Math.toRadians(yaw + 90.0F));
      double d4 = movementForward * d * d3 + movementSideways * d * d2;
      double d5 = movementForward * d * d2 - movementSideways * d * d3;
      return new double[]{d4, d5};
   }

   public static boolean isValid(Entity entity, double d) {
      if (d >= 360.0) {
         return true;
      }

      Vec3 cameraPosVec = mc.player.getEyePosition(1.0F);
      Vec3 center = entity.getBoundingBox().getCenter();
      Vec3 delta = center.subtract(cameraPosVec);
      double horizDist = Mth.length(delta.x, delta.z);
      float f = (float)(Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
      float f2 = (float)(-(Mth.atan2(delta.y, horizDist) * (180.0 / Math.PI)));
      Rotation rotation = new Rotation(f, f2);
      double d2 = Mth.degreesDifferenceAbs(rotation.yaw, mc.player.getYRot());
      double d3 = Mth.degreesDifferenceAbs(rotation.pitch, mc.player.getXRot());
      double horizDist2 = Math.hypot(d2, d3);
      return horizDist2 <= d;
   }

   public static boolean isValid(double d) {
      for (byte i = 0; i < d; i += 2) {
         AABB box = mc.player.getBoundingBox().move(0.0, -i, 0.0);
         if (!mc.level.collidesWithSuffocatingBlock(mc.player, box)) {
            return true;
         }
      }

      return false;
   }

   public static void performAction(double d) {
      LocalPlayer player = mc.player;
      if (player != null && isValid()) {
         float movementSideways = mc.player.input.getMoveVector().x;
         float movementForward = mc.player.input.getMoveVector().y;
         double d2 = Math.toRadians(computeFloat(movementForward, movementSideways));
         double d3 = -Mth.sin((float)d2) * d;
         double d4 = Mth.cos((float)d2) * d;
         player.push(d3, 0.0, d4);
      }
   }

   public static float computeFloat(Player player) {
      return player != null && mc.level != null
         ? (float)Math.sqrt(player.getDeltaMovement().x * player.getDeltaMovement().x + player.getDeltaMovement().z * player.getDeltaMovement().z)
         : 0.0F;
   }

   public static boolean isValidImpl() {
      if (mc.player == null) {
         return false;
      }

      if (mc.player.getY() < 0.0) {
         return true;
      }

      for (int i = (int)(mc.player.getY() - 1.0); i >= 1; i--) {
         if (!mc.level.getBlockState(BlockPos.containing(mc.player.getX(), i, mc.player.getZ())).isAir()) {
            return false;
         }
      }

      return !mc.player.onGround();
   }

   public static void setCount(int n) {
      count = n;
   }

   public static float getProgress() {
      if (mc.player == null) {
         return 0.0F;
      }

      float yaw = mc.player.getYRot();
      float f = 45.0F;
      ClientInput input = mc.player.input;
      if (input.getMoveVector().y < 0.0F) {
         f = -45.0F;
         yaw += 180.0F;
      }

      if (input.keyPresses.left()) {
         yaw -= f;
         if (input.getMoveVector().y == 0.0F) {
            yaw -= 45.0F;
         }
      } else if (input.keyPresses.right()) {
         yaw += f;
         if (input.getMoveVector().y == 0.0F) {
            yaw += 45.0F;
         }
      }

      return (yaw % 360.0F + 360.0F) % 360.0F;
   }

   public static void performAction() {
      if (mc.player != null) {
         mc.player.setDeltaMovement(0.0, mc.player.getDeltaMovement().y, 0.0);
         dev.southside.patch.McAccess.setMoveVector(mc.player.input, Vec2.ZERO);
      }
   }

   public void performActionEx() {
      Southside.INSTANCE.getEventBus().subscribe(this);
   }

   public static void performActionAlt() {
      if (mc.level != null) {
         for (Entity entity : mc.level.entitiesForRendering()) {
            entity.setPos(entity.position());
         }
      }
   }

   public static void setActiveValue(boolean flag) {
      activeValue = flag;
   }

   public static boolean isValidDirect() {
      BlockState blockState = mc.level.getBlockState(mc.player.blockPosition());
      return blockState.is(BlockTags.CLIMBABLE) || !mc.player.onGround() && mc.player.getDeltaMovement().y < 0.0 && blockState.getBlock() instanceof LadderBlock;
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.getDirection().equals(TransferOrigin.RECEIVE) && directionEvent.getPacket() instanceof ClientboundPlayerPositionPacket) {
         countPrimary = 0;
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState().equals(Stage.POST) && mc.player != null) {
         vector = mc.player.getDeltaMovement();
      }
   }

   public static boolean isBlockVisible(Entity entity) {
      Vec3 vec = new Vec3(0.0, 0.0, 0.0);
      Vec3 vec2 = new Vec3(0.0, 0.0, 0.0);
      dev.southside.patch.McAccess.setVec3(vec, mc.player.getX(), mc.player.getY() + mc.player.getEyeHeight(), mc.player.getZ());
      dev.southside.patch.McAccess.setVec3(vec2, entity.getX(), entity.getY(), entity.getZ());
      boolean flag = mc.level.clip(new ClipContext(vec, vec2, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, mc.player)).getType() == Type.MISS;
      dev.southside.patch.McAccess.setVec3(vec2, entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
      boolean flag2 = mc.level.clip(new ClipContext(vec, vec2, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, mc.player)).getType() == Type.MISS;
      return flag || flag2;
   }

   public static boolean isValidSafe() {
      if (mc.player.isUnderWater()) {
         return true;
      }

      boolean flag = false;
      int minY = (int)mc.player.getBoundingBox().minY;

      for (int i = Mth.floor(mc.player.getBoundingBox().minX); i < Mth.floor(mc.player.getBoundingBox().maxX) + 1; i++) {
         for (int j = Mth.floor(mc.player.getBoundingBox().minZ); j < Mth.floor(mc.player.getBoundingBox().maxZ) + 1; j++) {
            BlockPos pos = new BlockPos(i, minY, j);
            BlockState blockState = mc.level.getBlockState(pos);
            Block block = blockState.getBlock();
            if (block != Blocks.AIR) {
               if (!(block instanceof LiquidBlock)) {
                  return false;
               }

               flag = true;
            }
         }
      }

      return flag;
   }

   static {
      setValues(null);
   }

   public static void setValues(int[] values2) {
      values = values2;
   }
}
