package dev.southside.mixin.render;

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
import dev.southside.utils.RaytraceUtils;
import dev.southside.utils.WorldBoxRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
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
public abstract class MixinGameRenderer {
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
   @Unique
   private Matrix4f worldRenderMatrix;

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", shift = Shift.AFTER))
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
   }

   @Shadow
   protected abstract void bobHurt(PoseStack matrices, float f);

   @Redirect(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;pick(DFZ)Lnet/minecraft/world/phys/HitResult;")
   )
   private HitResult redirectFindCrosshairTarget(Entity entity, double d, float f, boolean flag) {
      if (entity != this.minecraft.player) {
         return entity.pick(d, f, flag);
      }

      Rotation currentRotation = RotationManager.getCurrentRotation();
      if (currentRotation == null) {
         currentRotation = new Rotation(entity.getViewYRot(f), entity.getViewXRot(f));
      }

      Entity cameraEntity = RaytraceUtils.mc.cameraEntity;
      if (cameraEntity == null) {
         return null;
      }

      Vec3 cameraPosVec = RaytraceUtils.mc.player.getEyePosition(f);
      float f2 = Mth.cos(-currentRotation.yaw * (float) (Math.PI / 180.0));
      float f3 = Mth.sin(-currentRotation.yaw * (float) (Math.PI / 180.0));
      float f4 = Mth.cos(currentRotation.pitch * (float) (Math.PI / 180.0));
      float f5 = Mth.sin(currentRotation.pitch * (float) (Math.PI / 180.0));
      Vec3 vec = new Vec3(f3 * f4, -f5, f2 * f4);
      Vec3 vec2 = cameraPosVec.add(vec.x * d, vec.y * d, vec.z * d);
      Fluid fluidHandling = flag ? Fluid.ANY : Fluid.NONE;
      return RaytraceUtils.mc.level.clip(new ClipContext(cameraPosVec, vec2, Block.OUTLINE, fluidHandling, cameraEntity));
   }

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
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"
      )
   )
   private void captureWorldRenderMatrix(
      LevelRenderer worldRenderer, GraphicsResourceAllocator objectAllocator, DeltaTracker renderTickCounter, boolean flag, Camera camera2, GameRenderer gameRenderer, Matrix4f matrix, Matrix4f matrix2
   ) {
      this.worldRenderMatrix = matrix;
      RainLove rainLove = Southside.INSTANCE.getModuleManager().getModule(RainLove.class);
      rainLove.setRenderingWorld(true);

      try {
         worldRenderer.renderLevel(objectAllocator, renderTickCounter, flag, camera2, gameRenderer, matrix, matrix2);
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
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(I)V", shift = Shift.BEFORE, ordinal = 1)
   )
   public void renderScreenOverlays(DeltaTracker renderTickCounter, boolean flag, CallbackInfo ci) {
      GuiGraphics context = new GuiGraphics(this.minecraft, this.renderBuffers.bufferSource());
      DrawContextEvent drawContextEvent = new DrawContextEvent(context, renderTickCounter.getGameTimeDeltaPartialTick(false));
      Southside.INSTANCE.getEventBus().dispatch(drawContextEvent);
      context.flush();
   }

   @Inject(
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/GameRenderer;renderHand:Z", opcode = 180, ordinal = 0),
      method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
   )
   void onRenderWorldField(DeltaTracker renderTickCounter, CallbackInfo ci) {
      ProjectionUtils.performAction(this.worldRenderMatrix, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix());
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
}
