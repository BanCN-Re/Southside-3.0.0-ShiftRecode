package dev.southside.utils.render;

import dev.southside.utils.math.Clamp;
import dev.southside.render.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.math.Axis;
import dev.southside.module.impl.client.Theme;
import dev.southside.render.GlHelper;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.MillisTimer;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class MarkDrawer {
   private static final Identifier FIREFLY_TEXTURE = Identifier.fromNamespaceAndPath("southside", "hud/firefly.png");
   private static final Identifier CAPTURE_TEXTURE = Identifier.fromNamespaceAndPath("southside", "hud/capture.png");
   public static Minecraft mc = Minecraft.getInstance();
   public static float factor;
   public static float factorValue;
   public static MillisTimer lastTimeUtil = new MillisTimer();
   public static float factorData = 1.0F;
   public static float factorRef;
   public static float factorPrimary = 1.0F;
   public static boolean active;

   public static void render(BufferBuilder bufferBuilder, boolean textured) {
      GlHelper.drawMesh(bufferBuilder.build(), textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR, textured, ProjectionUtils.getProjectionMatrix(), new Matrix4f(RenderSystem.getModelViewMatrixCopy()));
   }

   public static void render(BufferBuilder bufferBuilder) {
      render(bufferBuilder, false);
   }

   public static double computeDouble(double d) {
      return Math.abs(1.0 + Math.sin(d)) / 2.0;
   }

   public static float getTickDelta() {
      return mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
   }

   public static void disableBlend() {
      GlStateManager._disableBlend();
   }

   public static void performAction() {
      GlStateManager._enableBlend();
      GlStateManager._blendFuncSeparate(770, 771, 1, 771);
   }

   public static double computeDouble(double x, double y, double z) {
      return x + (y - x) * z;
   }

   public static float computeFloat(float x, float y, double z) {
      return (float)computeDouble(x, y, (float)z);
   }

   public static Color blendColor(Color color, int n) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Clamp.clamp(n, 0, 255));
   }

   public static Color blendColor(Color color, float f) {
      f = Math.min(1.0F, Math.max(0.0F, f));
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(color.getAlpha() * f));
   }

   public static void renderTH(int n, int n2, float f, float f2, Entity entity) {
      Camera camera = mc.gameRenderer.mainCamera();
      double d = computeDouble(entity.xo, entity.getX(), getTickDelta()) - camera.position().x;
      double d2 = computeDouble(entity.yo, entity.getY(), getTickDelta()) - camera.position().y;
      double d3 = computeDouble(entity.zo, entity.getZ(), getTickDelta()) - camera.position().z;
      float f3 = (float)computeDouble(entity.tickCount - 1, entity.tickCount, getTickDelta());
      GlStateManager._enableBlend();
      GlStateManager._blendFuncSeparate(770, 1, 770, 1);
      GlStateManager._activeTexture(33984);
      GlStateManager._bindTexture(GlHelper.getGlId(FIREFLY_TEXTURE));
      BufferBuilder bufferBuilder = GlHelper.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      boolean canSee = mc.player.hasLineOfSight(entity);
      if (canSee) {
         GlStateManager._enableDepthTest();
         // The depth buffer is reversed, so nearer fragments compare greater.
         GlStateManager._depthFunc(518);
         GlStateManager._depthMask(false);
      } else {
         GlStateManager._disableDepthTest();
      }

      for (int i = 0; i < 3; i++) {
         for (int j = 0; j <= n; j++) {
            double d4 = Math.toRadians(((j / 1.5F + f3) * n2 + i * 120) % (n2 * 360));
            double d5 = Math.sin(Math.toRadians(f3 * 2.5F + j * (i + 1)) * f2) / f;
            float f4 = (float)j / n;
            PoseStack matrices = new PoseStack();
            matrices.rotate(Axis.XP.rotationDegrees(camera.xRot()));
            matrices.rotate(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));
            matrices.translate(d + Math.cos(d4) * entity.getBbWidth(), d2 + 1.0 + d5, d3 + Math.sin(d4) * entity.getBbWidth());
            matrices.rotate(Axis.YP.rotationDegrees(-camera.yRot()));
            matrices.rotate(Axis.XP.rotationDegrees(camera.xRot()));
            Matrix4f positionMatrix = matrices.last().pose();
            int n3 = (int)(180.0F * f4);
            int rgb = blendColor(Theme.blendColor(n3), f4).getRGB();
            float f5 = Math.max(0.24F * f4, 0.2F);
            bufferBuilder.addVertex(positionMatrix, -f5, f5, 0.0F).setUv(0.0F, 1.0F).setColor(rgb);
            bufferBuilder.addVertex(positionMatrix, f5, f5, 0.0F).setUv(1.0F, 1.0F).setColor(rgb);
            bufferBuilder.addVertex(positionMatrix, f5, -f5, 0.0F).setUv(1.0F, 0.0F).setColor(rgb);
            bufferBuilder.addVertex(positionMatrix, -f5, -f5, 0.0F).setUv(0.0F, 0.0F).setColor(rgb);
         }
      }

      render(bufferBuilder, true);
      if (canSee) {
         GlStateManager._depthMask(true);
         GlStateManager._disableDepthTest();
      } else {
         GlStateManager._enableDepthTest();
      }

      GlStateManager._disableBlend();
   }

   public static void updateEntity(Entity entity) {
      Camera camera = mc.gameRenderer.mainCamera();
      double d = computeDouble(entity.xo, entity.getX(), getTickDelta()) - camera.position().x;
      double d2 = computeDouble(entity.yo, entity.getY(), getTickDelta()) - camera.position().y;
      double d3 = computeDouble(entity.zo, entity.getZ(), getTickDelta()) - camera.position().z;
      PoseStack matrices = new PoseStack();
      GlStateManager._disableDepthTest();
      GlStateManager._disableCull();
      matrices.rotate(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.rotate(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));
      matrices.translate(d, d2 + entity.getEyeHeight(entity.getPose()) / 2.0F, d3);
      matrices.rotate(Axis.YP.rotationDegrees(-camera.yRot()));
      matrices.rotate(Axis.XP.rotationDegrees(camera.xRot()));
      matrices.rotate(Axis.ZP.rotationDegrees(computeFloat(factorRef, factorData, getTickDelta())));
      GlStateManager._enableBlend();
      GlStateManager._blendFuncSeparate(770, 1, 770, 1);
      GlStateManager._activeTexture(33984);
      GlStateManager._bindTexture(GlHelper.getGlId(CAPTURE_TEXTURE));
      matrices.translate(-0.75, -0.75, -0.01);
      Matrix4f positionMatrix = matrices.last().pose();
      BufferBuilder bufferBuilder = GlHelper.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      bufferBuilder.addVertex(positionMatrix, 0.0F, 1.5F, 0.0F).setUv(0.0F, 1.0F).setColor(Theme.blendColor(90).getRGB());
      bufferBuilder.addVertex(positionMatrix, 1.5F, 1.5F, 0.0F).setUv(1.0F, 1.0F).setColor(Theme.blendColor(0).getRGB());
      bufferBuilder.addVertex(positionMatrix, 1.5F, 0.0F, 0.0F).setUv(1.0F, 0.0F).setColor(Theme.blendColor(180).getRGB());
      bufferBuilder.addVertex(positionMatrix, 0.0F, 0.0F, 0.0F).setUv(0.0F, 0.0F).setColor(Theme.blendColor(270).getRGB());
      render(bufferBuilder, true);
      GlStateManager._enableCull();
      GlStateManager._enableDepthTest();
      GlStateManager._blendFuncSeparate(770, 771, 770, 771);
      GlStateManager._disableBlend();
   }

   public static void render(PoseStack matrices, Entity entity) {
      double d = factor + (factorValue - factor) * getTickDelta();
      double d2 = computeDouble(d - 0.45F);
      double d3 = computeDouble(d);
      Camera camera = mc.gameRenderer.mainCamera();
      double d4 = entity.xo + (entity.getX() - entity.xo) * getTickDelta() - camera.position().x();
      double denom = entity.yo + (entity.getY() - entity.yo) * getTickDelta() - camera.position().y() + d2 * entity.getBbHeight();
      double d5 = entity.zo + (entity.getZ() - entity.zo) * getTickDelta() - camera.position().z();
      double denom2 = entity.yo + (entity.getY() - entity.yo) * getTickDelta() - camera.position().y() + d3 * entity.getBbHeight();
      matrices.pushPose();
      performAction();
      GlStateManager._disableCull();
      GlStateManager._disableDepthTest();
      BufferBuilder bufferBuilder = GlHelper.begin(PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

      for (int i = 0; i <= 30; i++) {
         float f = (float)(d4 + Math.cos(i * 6.28 / 30.0) * entity.getBbWidth() * 0.8);
         float f2 = (float)(d5 + Math.sin(i * 6.28 / 30.0) * entity.getBbWidth() * 0.8);
         bufferBuilder.addVertex(matrices.last().pose(), f, (float)denom2, f2).setColor(blendColor(Theme.blendColor(i), 170).getRGB());
         bufferBuilder.addVertex(matrices.last().pose(), f, (float)denom, f2).setColor(blendColor(Theme.blendColor(i), 0).getRGB());
      }

      render(bufferBuilder, false);
      GlStateManager._enableCull();
      disableBlend();
      GlStateManager._enableDepthTest();
      matrices.popPose();
   }

   public static void renderEx(PoseStack matrices, @NotNull Entity entity) {
      ArrayList list = new ArrayList();
      ArrayList list2 = new ArrayList();
      ArrayList list3 = new ArrayList();
      Camera camera = mc.gameRenderer.mainCamera();
      double d = entity.xo + (entity.getX() - entity.xo) * getTickDelta() - camera.position().x();
      double d2 = entity.yo + (entity.getY() - entity.yo) * getTickDelta() - camera.position().y();
      double d3 = entity.zo + (entity.getZ() - entity.zo) * getTickDelta() - camera.position().z();
      double height = entity.getBbHeight();

      for (int i = 0; i <= 361; i++) {
         double d4 = Math.sin(Math.toRadians(i));
         double d5 = Math.cos(Math.toRadians(i));
         list.add(new Vec3((float)(d5 * 0.5), height, (float)(d4 * 0.5)));
         double d6 = Math.sin(Math.toRadians((i + 120) % 360));
         double d7 = Math.cos(Math.toRadians(i + 120) % 360.0);
         list2.add(new Vec3((float)(d7 * 0.5), height, (float)(d6 * 0.5)));
         double d8 = Math.sin(Math.toRadians((i + 240) % 360));
         double d9 = Math.cos(Math.toRadians((i + 240) % 360));
         list3.add(new Vec3((float)(d9 * 0.5), height, (float)(d8 * 0.5)));
         height -= 0.004F;
      }

      matrices.pushPose();
      matrices.translate(d, d2, d3);
      performAction();
      GlStateManager._disableCull();
      GlStateManager._disableDepthTest();
      Matrix4f positionMatrix = matrices.last().pose();
      BufferBuilder bufferBuilder = GlHelper.begin(PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
      performAction(bufferBuilder, positionMatrix, list);
      bufferBuilder = GlHelper.begin(PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
      performAction(bufferBuilder, positionMatrix, list2);
      bufferBuilder = GlHelper.begin(PrimitiveTopology.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
      performAction(bufferBuilder, positionMatrix, list3);
      GlStateManager._enableCull();
      matrices.translate(-d, -d2, -d3);
      disableBlend();
      GlStateManager._enableDepthTest();
      matrices.popPose();
   }

   private static void performAction(BufferBuilder bufferBuilder, Matrix4f matrix, List<Vec3> list) {
      for (int i = 0; i < list.size() - 1; i++) {
         float f = 1.0F - (i + (float)lastTimeUtil.getElapsed() / 5.0F) % 360.0F / 60.0F;
         Vec3 vec = (Vec3)list.get(i);
         bufferBuilder.addVertex(matrix, (float)vec.x, (float)vec.y, (float)vec.z).setColor(blendColor(Theme.blendColor((int)(i / 20.0F)), (int)(f * 255.0F)).getRGB());
         Vec3 vec2 = (Vec3)list.get(i + 1);
         bufferBuilder.addVertex(matrix, (float)vec2.x, (float)vec2.y + 0.1F, (float)vec2.z)
            .setColor(blendColor(Theme.blendColor((int)(i / 20.0F)), (int)(f * 255.0F)).getRGB());
      }

      render(bufferBuilder, false);
   }

   public static void performActionEx() {
      factor = factorValue;
      factorValue += 0.15F;
      factorRef = factorData;
      factorData = factorData + factorPrimary;
      if (factorPrimary > 25.0F) {
         active = true;
      }

      if (factorPrimary < -25.0F) {
         active = false;
      }

      factorPrimary = active ? factorPrimary - 0.5F : factorPrimary + 0.5F;
   }

   static {
      lastTimeUtil.reset();
   }
}
