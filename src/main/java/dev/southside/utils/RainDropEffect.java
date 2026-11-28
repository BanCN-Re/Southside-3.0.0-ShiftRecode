package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class RainDropEffect {
   private static final long DEFAULT_LONG = 60000L;
   private static final double DEFAULT_DOUBLE = 0.055;
   private static final float DEFAULT_FLOAT = 0.032F;
   private static final float DEFAULT_FLOAT_VALUE = 0.055F;
   private static final int DEFAULT_INT = 235;
   private static final int DEFAULT_INT_VALUE = 190;
   private static final List<RainDropEffect.Inner> inners = new ArrayList<>();
   private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

   private RainDropEffect() {
   }

   public static void register() {
      if (REGISTERED.compareAndSet(false, true)) {
         NeoForge.EVENT_BUS.addListener(RainDropEffect::onClientTick);
         NeoForge.EVENT_BUS.addListener(RainDropEffect::onAfterEntities);
      }
   }

   public static void onMouseClick(double x, double y, double z) {
      register();
      inners.add(new RainDropEffect.Inner(x, y, z));
   }

   public static void clear() {
      inners.clear();
   }

   private static void onClientTick(ClientTickEvent.Post event) {
      performAction();
   }

   private static void performAction() {
      if (!inners.isEmpty()) {
         ClientLevel world = Minecraft.getInstance().level;
         long now = System.currentTimeMillis();
         Iterator<RainDropEffect.Inner> it = inners.iterator();

         while (it.hasNext()) {
            RainDropEffect.Inner inner = it.next();
            if (inner.resting) {
               if (now >= inner.expiresAt) {
                  it.remove();
               }
            } else if (world == null) {
               it.remove();
            } else {
               inner.y -= 0.055;
               BlockPos pos = BlockPos.containing(inner.x, inner.y - 0.001, inner.z);
               BlockState blockState = world.getBlockState(pos);
               VoxelShape collisionShape = blockState.getCollisionShape(world, pos);
               if (!collisionShape.isEmpty()) {
                  inner.y = pos.getY() + collisionShape.max(Axis.Y) + 0.012;
                  inner.resting = true;
                  inner.expiresAt = now + 60000L;
               } else if (inner.y < world.getMinY() - 1.0) {
                  it.remove();
               }
            }
         }
      }
   }

   private static void onAfterEntities(RenderLevelStageEvent.AfterEntities event) {
      if (!inners.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         BufferSource vertexConsumers = mc.renderBuffers().bufferSource();
         Camera camera = mc.gameRenderer.getMainCamera();
         Vec3 pos = camera.position();
         Quaternionf rotation = camera.rotation();
         PoseStack matrices = event.getPoseStack();
         RenderType renderType = RenderTypes.debugQuads();
         VertexConsumer buffer = vertexConsumers.getBuffer(renderType);
         Matrix4f positionMatrix = matrices.last().pose();
         boolean flag = Math.abs(positionMatrix.m30() + pos.x) < 0.5 && Math.abs(positionMatrix.m31() + pos.y) < 0.5 && Math.abs(positionMatrix.m32() + pos.z) < 0.5;
         double d = flag ? 0.0 : pos.x;
         double d2 = flag ? 0.0 : pos.y;
         double d3 = flag ? 0.0 : pos.z;

         for (RainDropEffect.Inner inner : inners) {
            matrices.pushPose();
            matrices.translate(inner.x - d, inner.y - d2, inner.z - d3);
            if (inner.resting) {
               performActionEx(buffer, matrices.last(), 0.055F, 190);
            } else {
               matrices.mulPose(rotation);
               performAction(buffer, matrices.last(), 0.032F, 235);
            }

            matrices.popPose();
         }

         vertexConsumers.endBatch(renderType);
      }
   }

   private static void performAction(VertexConsumer consumer, Pose entry, float f, int n) {
      color(consumer, entry, -f, -f, 0.0F, n);
      color(consumer, entry, f, -f, 0.0F, n);
      color(consumer, entry, f, f, 0.0F, n);
      color(consumer, entry, -f, f, 0.0F, n);
   }

   private static void performActionEx(VertexConsumer consumer, Pose entry, float f, int n) {
      color(consumer, entry, -f, 0.0F, -f, n);
      color(consumer, entry, f, 0.0F, -f, n);
      color(consumer, entry, f, 0.0F, f, n);
      color(consumer, entry, -f, 0.0F, f, n);
   }

   private static void color(VertexConsumer consumer, Pose entry, float f, float f2, float f3, int n) {
      consumer.addVertex(entry, f, f2, f3).setColor(255, 255, 255, n);
   }

   private static final class Inner {
      @SerializedName("x")
      public final double x;
      @SerializedName("y")
      public double y;
      @SerializedName("z")
      public final double z;
      @SerializedName("resting")
      public boolean resting;
      @SerializedName("expiresAt")
      public long expiresAt;

      public Inner(double x2, double y2, double z2) {
         this.x = x2;
         this.y = y2;
         this.z = z2;
      }
   }
}
