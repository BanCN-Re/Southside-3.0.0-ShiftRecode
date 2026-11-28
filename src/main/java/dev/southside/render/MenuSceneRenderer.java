package dev.southside.render;

import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.utils.IGameRendererExt;
import dev.southside.utils.MenuBlockParticles;
import dev.southside.utils.MenuIslandLandscape;
import dev.southside.utils.MenuPlayerPreview;
import dev.southside.utils.misc.StartRecord;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

public final class MenuSceneRenderer {
   public static final MenuSceneRenderer INSTANCE = new MenuSceneRenderer();
   private static final Vector3f vector = new Vector3f(0.55F, -0.85F, 0.8F).normalize();
   private static final Vector3f vectorValue = new Vector3f(-0.7F, 0.15F, -0.8F).normalize();
   private static final float DEFAULT_FLOAT = 0.074F;
   private static final float DEFAULT_FLOAT_VALUE = 0.05F;
   private static final Quaternionf orientation = Axis.XP.rotationDegrees(12.0F).mul(Axis.YP.rotationDegrees(-25.0F));
   @SerializedName("sky")
   private final MenuSkyRenderer sky = new MenuSkyRenderer();
   @SerializedName("landscape")
   private final MenuIslandLandscape landscape = new MenuIslandLandscape();
   @SerializedName("blockParticles")
   private final MenuBlockParticles blockParticles = new MenuBlockParticles(this.landscape);
   @SerializedName("player")
   private final MenuPlayerPreview player = new MenuPlayerPreview();
   @SerializedName("inverseScene")
   private final Matrix4f inverseScene = new Matrix4f();
   @SerializedName("epoch")
   private final long epoch = Util.getMillis();
   @SerializedName("lastFrame")
   private long lastFrame;
   @SerializedName("sceneValid")
   private boolean sceneValid;
   @SerializedName("blockPointerCaptured")
   private boolean blockPointerCaptured;
   private CachedOrthoProjectionMatrixBuffer menuProjectionBuffer;
   private GpuBuffer menuLightingBuffer;

   private MenuSceneRenderer() {
   }

   private void ensureGpuResources() {
      if (this.menuProjectionBuffer == null) {
         this.menuProjectionBuffer = new CachedOrthoProjectionMatrixBuffer("southside_menu_scene", 1000.0F, 21000.0F, true);
      }

      if (this.menuLightingBuffer == null) {
         this.menuLightingBuffer = RenderSystem.getDevice().createBuffer(() -> "Southside Menu Lighting UBO", 136, Lighting.UBO_SIZE);
         try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer buf = Std140Builder.onStack(stack, Lighting.UBO_SIZE).putVec3(vector).putVec3(vectorValue).get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.menuLightingBuffer.slice(), buf);
         }
      }
   }

   public void render(GuiGraphics context, float f, float f2, boolean flag) {
      this.sceneValid = false;
      Window window = Minecraft.getInstance().getWindow();
      int scaledWidth = window.getGuiScaledWidth();
      int scaledHeight = window.getGuiScaledHeight();
      if (scaledWidth > 0 && scaledHeight > 0) {
         long now = Util.getMillis();
         float f3 = (float)(now - this.epoch) / 1000.0F;
         float f4 = this.lastFrame == 0L ? 0.0F : Math.min(0.05F, (float)(now - this.lastFrame) / 1000.0F);
         this.lastFrame = now;
         this.player.performAction(f, f2, true, now, f4);
         this.blockParticles.update(now);
         IGameRendererExt.flushGui();
         this.sky.renderSky(context, scaledWidth, scaledHeight, f3);
         IGameRendererExt.flushGui();
         float f5 = Math.min(scaledHeight * 0.074F, scaledWidth * 0.05F);
         this.render(context, scaledWidth, scaledHeight, f3, now, f5, f, f2, flag);
         this.player.render(context, now);
         IGameRendererExt.flushGui();
      } else {
         this.player.performAction();
         this.blockPointerCaptured = false;
         this.blockParticles.clear();
      }
   }

   private void render(GuiGraphics context, int n, int n2, float f, long l, float f2, float f3, float f4, boolean flag) {
      this.ensureGpuResources();
      Minecraft mc = Minecraft.getInstance();
      Window window = mc.getWindow();
      RenderTarget mainTarget = mc.getMainRenderTarget();
      boolean flag2 = GL11.glIsEnabled(2929);
      boolean flag3 = GL11.glGetBoolean(2930);
      int n3 = GL11.glGetInteger(2932);
      boolean flag4 = GL11.glIsEnabled(2884);
      boolean flag5 = GL11.glIsEnabled(3042);
      int n4 = GL11.glGetInteger(32969);
      int n5 = GL11.glGetInteger(32968);
      int n6 = GL11.glGetInteger(32971);
      int n7 = GL11.glGetInteger(32970);
      PoseStack matrices = new PoseStack();
      MultiBufferSource.BufferSource vertexConsumers = mc.renderBuffers().bufferSource();
      GpuBufferSlice prevFog = RenderSystem.getShaderFog();
      RenderSystem.backupProjectionMatrix();
      Matrix4fStack mvStack = RenderSystem.getModelViewStack();
      mvStack.pushMatrix();

      try {
         if (mainTarget.getDepthTexture() != null) {
            RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(mainTarget.getDepthTexture(), 1.0);
         }

         float projW = (float)window.getWidth() / (float)window.getGuiScale();
         float projH = (float)window.getHeight() / (float)window.getGuiScale();
         RenderSystem.setProjectionMatrix(this.menuProjectionBuffer.getBuffer(projW, projH), ProjectionType.ORTHOGRAPHIC);
         GpuBufferSlice noFog = IGameRendererExt.getNoFogBuffer();
         if (noFog != null) {
            RenderSystem.setShaderFog(noFog);
         }

         RenderSystem.setShaderLights(this.menuLightingBuffer.slice(0L, Lighting.UBO_SIZE));
         mvStack.identity();
         mvStack.translate(0.0F, 0.0F, -11000.0F);
         matrices.translate(n * 0.75F, n2 * 0.6F, 120.0F);
         matrices.scale(f2, -f2, f2);
         matrices.mulPose(orientation);
         this.inverseScene.set(matrices.last().pose()).invert();
         this.sceneValid = this.inverseScene.isFinite();
         this.landscape.render(matrices, vertexConsumers);
         this.player.render(matrices, vertexConsumers, f, l, f2);
         vertexConsumers.endBatch();
         this.landscape.render(matrices, vertexConsumers, this.player.getVisibility());
         vertexConsumers.endBatch();
         MenuIslandLandscape.Entry2 entry2 = flag ? this.getEntry2(f3, f4) : null;
         if (entry2 != null) {
            this.render(context, matrices, entry2.getBlock(), f2);
         }

         this.blockParticles.render(matrices, vertexConsumers, orientation);
         vertexConsumers.endBatch();
      } finally {
         mvStack.popMatrix();
         RenderSystem.restoreProjectionMatrix();
         RenderSystem.setShaderFog(prevFog);
         mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_FLAT);
         if (mainTarget.getDepthTexture() != null) {
            RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(mainTarget.getDepthTexture(), 1.0);
         }

         GlStateManager._depthMask(flag3);
         GlStateManager._depthFunc(n3);
         if (flag2) {
            GlStateManager._enableDepthTest();
         } else {
            GlStateManager._disableDepthTest();
         }

         if (flag4) {
            GlStateManager._enableCull();
         } else {
            GlStateManager._disableCull();
         }

         GlStateManager._blendFuncSeparate(n4, n5, n6, n7);
         if (flag5) {
            GlStateManager._enableBlend();
         } else {
            GlStateManager._disableBlend();
         }
      }
   }

   private void render(GuiGraphics context, PoseStack matrices, MenuIslandLandscape.Entry entry, float f) {
      MultiBufferSource.BufferSource vertexConsumers = Minecraft.getInstance().renderBuffers().bufferSource();
      matrices.pushPose();

      try {
         matrices.translate(0.0F, 0.0F, f * 0.002F);
         matrices.scale(1.0039216F, 1.0039216F, 1.0039216F);
         this.landscape.drawOutline(matrices, vertexConsumers, entry);
         vertexConsumers.endBatch();
      } finally {
         matrices.popPose();
      }
   }

   public boolean isValid(double d, double d2, int n) {
      if (n == 0 && this.sceneValid) {
         MenuIslandLandscape.Entry2 entry2 = this.getEntry2(d, d2);
         if (entry2 != null && this.landscape.isValid(entry2.getBlock())) {
            this.blockParticles.performAction(entry2.getBlock(), Util.getMillis());
            this.blockPointerCaptured = true;
            return true;
         } else {
            return this.player.isValid(d, d2, n);
         }
      } else {
         return false;
      }
   }

   private MenuIslandLandscape.Entry2 getEntry2(double x, double y) {
      if (!this.sceneValid) {
         return null;
      }

      MenuIslandLandscape.Entry2 hitResult = this.landscape.raycast(StartRecord.getStartRecord(this.inverseScene, x, y));
      return hitResult != null && hitResult.getFraction() < this.player.computeDouble(x, y) ? hitResult : null;
   }

   public boolean isValid(double x, double y) {
      return this.blockPointerCaptured ? true : this.player.isValid(x, y);
   }

   public boolean isKeyDown(int n) {
      if (n == 0 && this.blockPointerCaptured) {
         this.blockPointerCaptured = false;
         return true;
      } else {
         return this.player.isKeyDown(n);
      }
   }

   public void closeGpuResources() {
      if (this.menuProjectionBuffer != null) {
         this.menuProjectionBuffer.close();
         this.menuProjectionBuffer = null;
      }
      if (this.menuLightingBuffer != null) {
         this.menuLightingBuffer.close();
         this.menuLightingBuffer = null;
      }
   }

   public void performAction() {
      this.player.performAction();
      this.sceneValid = false;
      this.blockPointerCaptured = false;
      this.blockParticles.clear();
      this.landscape.performAction();
      this.lastFrame = 0L;
   }
}
