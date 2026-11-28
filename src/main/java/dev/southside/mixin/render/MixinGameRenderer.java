package dev.southside.mixin.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.event.events.CameraEvent;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.module.impl.render.MotionBlur;
import dev.southside.module.impl.render.NoRender;
import dev.southside.module.impl.render.RainLove;
import dev.southside.render.ProjectionUtils;
import dev.southside.render.GlStateTracker;
import dev.southside.render.MSAA;
import dev.southside.utils.IGameRendererExt;
import dev.southside.utils.RaytraceUtils;
import dev.southside.utils.WorldBoxRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import dev.southside.utils.RotationManager;
import dev.southside.utils.Rotation;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, priority = 4514)
public abstract class MixinGameRenderer implements IGameRendererExt {
   @Shadow
   @Final
   Minecraft minecraft;
   @Shadow
   private long lastActiveTime;
   @Shadow
   private boolean effectActive;
   @Shadow
   @Final
   private RenderBuffers renderBuffers;
   @Shadow
   @Final
   private Camera mainCamera;
   @Shadow
   @Final
   GuiRenderState guiRenderState;
   @Shadow
   @Final
   private GuiRenderer guiRenderer;
   @Shadow
   @Final
   private FogRenderer fogRenderer;
   @Unique
   private Matrix4f worldRenderMatrix;
   @Unique
   private Matrix4f worldProjectionMatrix;

   @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V", shift = Shift.BEFORE))
   private void blurWorld(DeltaTracker renderTickCounter, boolean flag, CallbackInfo ci) {
      Southside southside = Southside.INSTANCE;
      if (southside != null && southside.getModuleManager() != null) {
         southside.getModuleManager().getModule(MotionBlur.class).render();
      }
   }

   @Inject(method = {"resetData", "close"}, at = @At("HEAD"))
   private void releaseMotionBlur(CallbackInfo ci) {
      Southside southside = Southside.INSTANCE;
      if (southside != null && southside.getModuleManager() != null) {
         southside.getModuleManager().getModule(MotionBlur.class).renderEx();
      }
      dev.southside.render.MenuSceneRenderer.INSTANCE.closeGpuResources();
   }

   @Shadow
   protected abstract void bobHurt(PoseStack matrices, float f);

   @Redirect(
      method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F")
   )
   private float suppressNauseaInterpolation(float x, float y, float z) {
      NoRender noRender = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return noRender.isEnabled() && noRender.nausea.getValue() ? 0.0F : Mth.lerp(x, y, z);
   }

   @Redirect(
      method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"
      )
   )
   private void captureWorldRenderMatrix(
      LevelRenderer worldRenderer,
      GraphicsResourceAllocator objectAllocator,
      DeltaTracker renderTickCounter,
      boolean flag,
      Camera camera2,
      Matrix4f matrix,
      Matrix4f projectionMatrix,
      Matrix4f cullingProjectionMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean renderSky
   ) {
      this.worldRenderMatrix = new Matrix4f(matrix);
      this.worldProjectionMatrix = new Matrix4f(projectionMatrix);
      RainLove rainLove = Southside.INSTANCE.getModuleManager().getModule(RainLove.class);
      rainLove.setRenderingWorld(true);

      try {
         worldRenderer.renderLevel(objectAllocator, renderTickCounter, flag, camera2, matrix, projectionMatrix, cullingProjectionMatrix, fogBuffer, fogColor, renderSky);
      } finally {
         rainLove.setRenderingWorld(false);
      }
   }

   @Inject(
      method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
      at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=hand")
   )
   private void renderWorldOverlays(DeltaTracker renderTickCounter, CallbackInfo ci) {
      GlStateTracker.glStateNode = null;
      GlStateTracker.GL_STATE_NODE.depthTestEnabled = GL11C.glIsEnabled(2929);
      GlStateTracker.GL_STATE_NODE.blendEnabled = GL11C.glIsEnabled(3042);
      GlStateTracker.GL_STATE_NODE.cullEnabled = GL11C.glIsEnabled(2884);
      GlStateTracker.GL_STATE_NODE.scissorEnabled = GL11C.glIsEnabled(3089);
      PoseStack matrices = new PoseStack();
      MSAA.runTask(() -> {
         matrices.pushPose();
         WorldBoxRenderer.render(matrices);
         CameraEvent cameraEvent = new CameraEvent(this.mainCamera, matrices, renderTickCounter.getGameTimeDeltaPartialTick(false));
         Southside.INSTANCE.getEventBus().dispatch(cameraEvent);
         WorldBoxRenderer.performAction();
         matrices.popPose();
      });
      GlStateTracker.glStateNode = null;
      if (GlStateTracker.GL_STATE_NODE.depthTestEnabled) {
         GlStateManager._enableDepthTest();
      } else {
         GlStateManager._disableDepthTest();
      }

      if (GlStateTracker.GL_STATE_NODE.blendEnabled) {
         GlStateManager._enableBlend();
      } else {
         GlStateManager._disableBlend();
      }

      if (GlStateTracker.GL_STATE_NODE.cullEnabled) {
         GlStateManager._enableCull();
      } else {
         GlStateManager._disableCull();
      }

      if (GlStateTracker.GL_STATE_NODE.scissorEnabled) {
         GlStateManager._enableScissorTest();
      } else {
         GlStateManager._disableScissorTest();
      }
   }

   @Inject(
      method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0, shift = Shift.BEFORE)
   )
   public void renderScreenOverlays(DeltaTracker renderTickCounter, boolean flag, CallbackInfo ci) {
      if (!this.minecraft.isGameLoadFinished()) {
         return;
      }
      GpuBufferSlice noFog = this.fogRenderer.getBuffer(FogRenderer.FogMode.NONE);
      this.guiRenderer.render(noFog);
      int mouseX = (int)this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
      int mouseY = (int)this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());
      GuiGraphics context = new GuiGraphics(this.minecraft, this.guiRenderState, mouseX, mouseY);
      DrawContextEvent drawContextEvent = new DrawContextEvent(context, renderTickCounter.getGameTimeDeltaPartialTick(false));
      Southside.INSTANCE.getEventBus().dispatch(drawContextEvent);
      this.guiRenderer.render(noFog);
   }

   @Inject(
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(FZLorg/joml/Matrix4f;)V", shift = Shift.BEFORE),
      method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
   )
   void onRenderWorldField(DeltaTracker renderTickCounter, CallbackInfo ci) {
      if (this.worldRenderMatrix != null && this.worldProjectionMatrix != null) {
         ProjectionUtils.performAction(this.worldRenderMatrix, RenderSystem.getModelViewMatrix(), this.worldProjectionMatrix);
      }
   }

   @Inject(
      method = "bobHurt(Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onTiltViewWhenHurtHead(PoseStack matrices, float f, CallbackInfo ci) {
      NoRender noRender = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      if (noRender.isEnabled() && noRender.hurtCam.getValue()) {
         ci.cancel();
      }
   }

   @Shadow
   protected abstract void bobView(PoseStack matrices, float f);

   @Shadow
   public abstract void tick();

   @Override
   public void southside$flushGui() {
      this.guiRenderer.render(this.fogRenderer.getBuffer(FogRenderer.FogMode.NONE));
   }

   @Override
   public GpuBufferSlice southside$getNoFogBuffer() {
      return this.fogRenderer.getBuffer(FogRenderer.FogMode.NONE);
   }
}
