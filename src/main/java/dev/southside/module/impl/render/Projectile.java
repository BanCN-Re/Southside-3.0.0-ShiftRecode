package dev.southside.module.impl.render;

import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.events.CameraEvent;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.impl.player.Stuck;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.BoxMeshRenderer;
import dev.southside.utils.misc.BezierUtil;
import java.awt.Color;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class Projectile extends Module {
   private static final Color LINE_COLOR = new Color(230, 230, 230, 255);
   private static final Color HIGHLIGHT_COLOR = new Color(105, 140, 255, 255);
   private static final int RING_SEGMENTS = 6;
   private static final int MAX_STEPS = 500;

   private final BezierUtil x = new BezierUtil(10.0F, 0.0F);
   private final BezierUtil y = new BezierUtil(10.0F, 0.0F);
   private final BezierUtil z = new BezierUtil(10.0F, 0.0F);
   private final BezierUtil rotX = new BezierUtil(4.0F, 0.0F);
   private final BezierUtil rotZ = new BezierUtil(4.0F, 0.0F);
   public final BooleanValue tntValue = new BooleanValue("TNT", true);

   public Projectile() {
      super(Category.Render, "Projectile", "投掷物");
   }

   @EventTarget
   public void onCamera(CameraEvent event) {
      if (mc2.level == null || mc2.player == null || BoxMeshRenderer.renderMeshValue == null) {
         return;
      }

      var mainHand = mc2.player.getMainHandItem();
      if (mainHand.isEmpty()) {
         return;
      }

      boolean isBow = false;
      float pitchDifference = 0.0F;
      float motionFactor = 1.5F;
      float motionSlowdown = 0.99F;
      float gravity;
      float size;
      Item heldItem = mainHand.getItem();

      if (heldItem instanceof BowItem) {
         if (!mc2.player.isUsingItem() || !(mc2.player.getUseItem().getItem() instanceof BowItem)) {
            return;
         }
         isBow = true;
         gravity = 0.05F;
         size = 0.3F;
         float power = mc2.player.getTicksUsingItem(event.tickDelta) / 20.0F;
         power = (power * power + power * 2.0F) / 3.0F;
         if (power < 0.1D) {
            return;
         }
         if (power > 1.0F) {
            power = 1.0F;
         }
         motionFactor = power * 3.0F;
      } else if (heldItem instanceof FishingRodItem) {
         gravity = 0.04F;
         size = 0.25F;
         motionSlowdown = 0.92F;
      } else if (heldItem instanceof ThrowablePotionItem) {
         gravity = 0.03F;
         size = 0.25F;
         pitchDifference = -20.0F;
         motionFactor = 0.5F;
      } else if (heldItem == Items.TNT && Boolean.TRUE.equals(this.tntValue.getValue())) {
         gravity = 0.05F;
         size = 0.25F;
      } else if (heldItem instanceof SnowballItem || heldItem instanceof EnderpearlItem || heldItem instanceof EggItem) {
         gravity = 0.03F;
         size = 0.25F;
      } else {
         return;
      }

      float pt = event.tickDelta;
      double renderPosX = Mth.lerp(pt, mc2.player.xo, mc2.player.getX());
      double renderPosY = Mth.lerp(pt, mc2.player.yo, mc2.player.getY());
      double renderPosZ = Mth.lerp(pt, mc2.player.zo, mc2.player.getZ());

      float yaw = mc2.player.getViewYRot(pt);
      float pitch = mc2.player.getViewXRot(pt);
      float yawRad = yaw / 180.0F * (float)Math.PI;
      float pitchRad = pitch / 180.0F * (float)Math.PI;
      float thrownPitchRad = (pitch + pitchDifference) / 180.0F * (float)Math.PI;

      double posX = renderPosX - Mth.cos(yawRad) * 0.16F;
      double posY = renderPosY + mc2.player.getEyeHeight() - 0.10000000149011612D;
      double posZ = renderPosZ - Mth.sin(yawRad) * 0.16F;

      double scale = isBow ? 1.0D : 0.4D;
      double motionX = -Mth.sin(yawRad) * Mth.cos(pitchRad) * scale;
      double motionY = -Mth.sin(thrownPitchRad) * scale;
      double motionZ = Mth.cos(yawRad) * Mth.cos(pitchRad) * scale;

      double distance = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
      if (distance < 1.0E-7D) {
         return;
      }
      motionX = (motionX / distance) * motionFactor;
      motionY = (motionY / distance) * motionFactor;
      motionZ = (motionZ / distance) * motionFactor;

      Stuck stuck = Southside.INSTANCE != null && Southside.INSTANCE.getModuleManager() != null
         ? Southside.INSTANCE.getModuleManager().getModule(Stuck.class)
         : null;
      if (stuck == null || !stuck.isEnabled()) {
         motionY += mc2.player.getDeltaMovement().y;
      }

      PredictionResult hit = this.predictAndDraw(posX, posY, posZ, motionX, motionY, motionZ, motionSlowdown, size, gravity);

      Vec3 camPos = event.camera.position();
      this.x.update((float)(hit.posX - camPos.x));
      this.y.update((float)(hit.posY - camPos.y));
      this.z.update((float)(hit.posZ - camPos.z));

      Color pointColor = LINE_COLOR;
      Matrix4f matrix = new Matrix4f().translate((float)(camPos.x + this.x.get()), (float)(camPos.y + this.y.get()), (float)(camPos.z + this.z.get()));

      if (hit.hasLanded) {
         Direction side = hit.landingSide;
         if (side != null) {
            int sideIdx = side.get3DDataValue();
            if (sideIdx == 1 && heldItem instanceof EnderpearlItem) {
               pointColor = HIGHLIGHT_COLOR;
            } else if (sideIdx == 2 || sideIdx == 3) {
               this.rotX.update(1.0F);
               this.rotZ.update(0.0F);
               rotateNormalizedAxis(matrix, 90.0F, this.rotX.get(), 0.0F, this.rotZ.get());
            } else if (sideIdx == 4 || sideIdx == 5) {
               this.rotX.update(0.0F);
               this.rotZ.update(1.0F);
               rotateNormalizedAxis(matrix, 90.0F, this.rotX.get(), 0.0F, this.rotZ.get());
            }
         }
         if (hit.hitEntity) {
            pointColor = HIGHLIGHT_COLOR;
         }
      }

      this.renderPoint(matrix, pointColor);
   }

   private PredictionResult predictAndDraw(
      double posX,
      double posY,
      double posZ,
      double motionX,
      double motionY,
      double motionZ,
      double motionSlowdown,
      double size,
      double gravity
   ) {
      boolean hasLanded = false;
      boolean hitEntity = false;
      Direction landingSide = null;
      double endX = posX;
      double endY = posY;
      double endZ = posZ;
      double minY = mc2.level.getMinY() - 60.0D;

      int prevVertex = emitLineVertex(posX, posY, posZ, LINE_COLOR);

      for (int step = 0; step < MAX_STEPS && !hasLanded && posY > minY; step++) {
         Vec3 posBefore = new Vec3(posX, posY, posZ);
         Vec3 posAfter = new Vec3(posX + motionX, posY + motionY, posZ + motionZ);

         BlockHitResult blockHit = mc2.level.clip(new ClipContext(posBefore, posAfter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc2.player));
         if (blockHit != null && blockHit.getType() == HitResult.Type.BLOCK) {
            hasLanded = true;
            posAfter = blockHit.getLocation();
            landingSide = blockHit.getDirection();
            endX = posAfter.x;
            endY = posAfter.y;
            endZ = posAfter.z;
         }

         AABB arrowBox = new AABB(posX - size, posY - size, posZ - size, posX + size, posY + size, posZ + size);
         for (Entity entity : mc2.level.getEntities(mc2.player, arrowBox.expandTowards(motionX, motionY, motionZ).inflate(1.0D))) {
            if (entity.isPickable()) {
               AABB expanded = entity.getBoundingBox().inflate(size);
               Optional<Vec3> entityIntercept = expanded.clip(posBefore, posAfter);
               if (entityIntercept.isPresent()) {
                  hitEntity = true;
                  hasLanded = true;
                  Vec3 hitVec = entityIntercept.get();
                  posAfter = hitVec;
                  landingSide = null;
                  endX = hitVec.x;
                  endY = hitVec.y;
                  endZ = hitVec.z;
               }
            }
         }

         if (hasLanded) {
            int nextVertex = emitLineVertex(endX, endY, endZ, LINE_COLOR);
            BoxMeshRenderer.renderMeshValue.performAction(prevVertex, nextVertex);
            break;
         }

         posX += motionX;
         posY += motionY;
         posZ += motionZ;
         endX = posX;
         endY = posY;
         endZ = posZ;

         BlockPos blockPos = BlockPos.containing(posX, posY, posZ);
         BlockState blockState = mc2.level.getBlockState(blockPos);
         if (blockState.getFluidState().is(FluidTags.WATER)) {
            motionX *= 0.6D;
            motionY *= 0.6D;
            motionZ *= 0.6D;
         } else {
            motionX *= motionSlowdown;
            motionY *= motionSlowdown;
            motionZ *= motionSlowdown;
         }
         motionY -= gravity;

         int nextVertex = emitLineVertex(posX, posY, posZ, LINE_COLOR);
         BoxMeshRenderer.renderMeshValue.performAction(prevVertex, nextVertex);
         prevVertex = nextVertex;
      }

      return new PredictionResult(endX, endY, endZ, hitEntity, hasLanded, landingSide);
   }

   private void renderPoint(Matrix4f matrix, Color color) {
      matrix.rotate((float)Math.toRadians(90.0D), 1.0F, 0.0F, 0.0F);
      drawHexagonRing(matrix, 0.5F, color);
      drawHexagonRing(matrix, 0.1F, color);
   }

   private static void drawHexagonRing(Matrix4f matrix, float radius, Color color) {
      int[] vertices = new int[RING_SEGMENTS];
      Vector3f tmp = new Vector3f();
      for (int i = 0; i < RING_SEGMENTS; i++) {
         double angle = (Math.PI * 2.0D * i) / RING_SEGMENTS;
         tmp.set((float)(Math.cos(angle) * radius), (float)(Math.sin(angle) * radius), 0.0F);
         matrix.transformPosition(tmp);
         vertices[i] = emitLineVertex(tmp.x, tmp.y, tmp.z, color);
      }
      for (int i = 0; i < RING_SEGMENTS; i++) {
         BoxMeshRenderer.renderMeshValue.performAction(vertices[i], vertices[(i + 1) % RING_SEGMENTS]);
      }
   }

   private static int emitLineVertex(double x, double y, double z, Color color) {
      return BoxMeshRenderer.renderMeshValue.getMesh(x, y, z).getMesh(color).getHeight();
   }

   private static void rotateNormalizedAxis(Matrix4f matrix, float angleDeg, float ax, float ay, float az) {
      float len = (float)Math.sqrt(ax * ax + ay * ay + az * az);
      if (len > 1.0E-5F) {
         matrix.rotate((float)Math.toRadians(angleDeg), ax / len, ay / len, az / len);
      }
   }

   private record PredictionResult(double posX, double posY, double posZ, boolean hitEntity, boolean hasLanded, Direction landingSide) {
   }
}
