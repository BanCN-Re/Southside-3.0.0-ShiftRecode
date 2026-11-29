package dev.southside.patch.hooks;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.southside.Southside;
import dev.southside.event.events.CameraEvent;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.event.events.HandEvent;
import dev.southside.event.events.RenderStateEvent;
import dev.southside.event.events.TransformationEvent;
import dev.southside.module.ModuleManager;
import dev.southside.module.impl.render.BrokenClouds;
import dev.southside.module.impl.render.FullBright;
import dev.southside.module.impl.render.LineBreakFormattor;
import dev.southside.module.impl.render.MotionBlur;
import dev.southside.module.impl.render.MotionCamera;
import dev.southside.module.impl.render.NameTags;
import dev.southside.module.impl.render.NoRender;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.module.impl.render.RainLove;
import dev.southside.module.impl.render.ViewClip;
import dev.southside.module.impl.render.WorldManager;
import dev.southside.module.impl.world.EntityEditor;
import dev.southside.patch.McAccess;
import dev.southside.patch.StateStore;
import dev.southside.render.GlStateTracker;
import dev.southside.render.MSAA;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.HeldItemAnimationGuard;
import dev.southside.utils.IslandVisitorEntity;
import dev.southside.utils.RotationManager;
import dev.southside.utils.WingsFeatureRenderer;
import dev.southside.utils.WorldBoxRenderer;
import dev.southside.utils.heypixel.VIPList;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.particle.FireworkParticles.OverlayParticle;
import net.minecraft.client.particle.FireworkParticles.Starter;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.client.renderer.entity.state.DonkeyRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PigRenderState;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.client.renderer.entity.state.SkeletonRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11C;

public final class RenderHooks {
   private static boolean brokenCloudsFlag = false;
   private static float motionCameraDistance = -1.0F;
   private static final float SEATED_LEAN_SIN = (float) Math.sin(-0.16F);
   private static final float SEATED_LEAN_COS = (float) Math.cos(-0.16F);

   private RenderHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   // ---- GameRenderer hooks ----

   public static void blurWorld() {
      if (ready()) {
         Southside.INSTANCE.getModuleManager().getModule(MotionBlur.class).render();
      }
   }

   public static void releaseMotionBlur() {
      if (ready()) {
         Southside.INSTANCE.getModuleManager().getModule(MotionBlur.class).renderEx();
      }
   }

   public static float suppressNauseaLerp(float a, float b, float c) {
      if (ready()) {
         NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
         if (nr != null && nr.isEnabled() && nr.nausea.getValue()) {
            return 0.0F;
         }
      }
      return Mth.lerp(a, b, c);
   }

   public static void captureWorldRenderMatrix(
      LevelRenderer worldRenderer,
      GraphicsResourceAllocator allocator,
      DeltaTracker deltaTracker,
      boolean flag,
      Camera camera,
      Matrix4f modelView,
      Matrix4f projection,
      Matrix4f cullingProj,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean renderSky
   ) {
      StateStore.worldRenderMatrix = new Matrix4f(modelView);
      StateStore.worldProjectionMatrix = new Matrix4f(projection);
      RainLove rl = ready() ? Southside.INSTANCE.getModuleManager().getModule(RainLove.class) : null;
      if (rl != null) rl.setRenderingWorld(true);
      try {
         worldRenderer.renderLevel(allocator, deltaTracker, flag, camera, modelView, projection, cullingProj, fogBuffer, fogColor, renderSky);
      } finally {
         if (rl != null) rl.setRenderingWorld(false);
      }
   }

   public static void renderWorldOverlays(GameRenderer gr, DeltaTracker dt) {
      if (!ready()) return;
      Camera mainCamera = McAccess.getObject(GameRenderer.class, gr, "mainCamera");
      GlStateTracker.glStateNode = null;
      GlStateTracker.GL_STATE_NODE.depthTestEnabled = GL11C.glIsEnabled(2929);
      GlStateTracker.GL_STATE_NODE.blendEnabled = GL11C.glIsEnabled(3042);
      GlStateTracker.GL_STATE_NODE.cullEnabled = GL11C.glIsEnabled(2884);
      GlStateTracker.GL_STATE_NODE.scissorEnabled = GL11C.glIsEnabled(3089);
      PoseStack matrices = new PoseStack();
      MSAA.runTask(() -> {
         matrices.pushPose();
         WorldBoxRenderer.render(matrices);
         Southside.INSTANCE.getEventBus().dispatch(new CameraEvent(mainCamera, matrices, dt.getGameTimeDeltaPartialTick(false)));
         WorldBoxRenderer.performAction();
         matrices.popPose();
      });
      GlStateTracker.glStateNode = null;
      if (GlStateTracker.GL_STATE_NODE.depthTestEnabled) GlStateManager._enableDepthTest(); else GlStateManager._disableDepthTest();
      if (GlStateTracker.GL_STATE_NODE.blendEnabled) GlStateManager._enableBlend(); else GlStateManager._disableBlend();
      if (GlStateTracker.GL_STATE_NODE.cullEnabled) GlStateManager._enableCull(); else GlStateManager._disableCull();
      if (GlStateTracker.GL_STATE_NODE.scissorEnabled) GlStateManager._enableScissorTest(); else GlStateManager._disableScissorTest();
   }

   public static void onBeforeRenderItemInHand() {
      if (StateStore.worldRenderMatrix != null && StateStore.worldProjectionMatrix != null) {
         ProjectionUtils.performAction(StateStore.worldRenderMatrix, RenderSystem.getModelViewMatrix(), StateStore.worldProjectionMatrix);
      }
   }

   public static void renderScreenOverlays(GameRenderer gr, DeltaTracker dt) {
      if (!ready()) return;
      Minecraft mc = McAccess.getObject(GameRenderer.class, gr, "minecraft");
      if (mc == null || !mc.isGameLoadFinished()) return;
      FogRenderer fog = McAccess.getObject(GameRenderer.class, gr, "fogRenderer");
      GuiRenderer guiRenderer = McAccess.getObject(GameRenderer.class, gr, "guiRenderer");
      GuiRenderState guiRenderState = McAccess.getObject(GameRenderer.class, gr, "guiRenderState");
      GpuBufferSlice noFog = fog.getBuffer(FogRenderer.FogMode.NONE);
      guiRenderer.render(noFog);
      int mouseX = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
      int mouseY = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
      GuiGraphics context = new GuiGraphics(mc, guiRenderState, mouseX, mouseY);
      Southside.INSTANCE.getEventBus().dispatch(new DrawContextEvent(context, dt.getGameTimeDeltaPartialTick(false)));
      guiRenderer.render(noFog);
   }

   public static boolean shouldCancelBobHurt() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.isEnabled() && nr.hurtCam.getValue();
   }

   // ---- LevelRenderer hooks ----

   public static void captureCullFrustum(Frustum frustum) {
      StateStore.levelRendererFrustum = frustum;
   }

   public static CloudStatus applyBrokenCloudMode(LevelRenderer lr, CloudStatus orig) {
      boolean broken = BrokenClouds.isValidEx();
      if (brokenCloudsFlag != broken) {
         brokenCloudsFlag = broken;
         CloudRenderer cr = McAccess.getObject(LevelRenderer.class, lr, "cloudRenderer");
         if (cr != null) cr.markForRebuild();
      }
      return broken ? CloudStatus.FAST : orig;
   }

   // ---- ItemInHandRenderer hooks ----

   public static ItemStack redirectMainHandTick(LocalPlayer player) {
      HandEvent ev = new HandEvent(InteractionHand.MAIN_HAND, player.getMainHandItem());
      if (ready() && player == Minecraft.getInstance().player) {
         Southside.INSTANCE.getEventBus().postCancellable(ev);
      }
      return ev.getItemStack();
   }

   public static ItemStack redirectOffHandTick(LocalPlayer player) {
      HandEvent ev = new HandEvent(InteractionHand.OFF_HAND, player.getOffhandItem());
      if (ready() && player == Minecraft.getInstance().player) {
         Southside.INSTANCE.getEventBus().postCancellable(ev);
      }
      return ev.getItemStack();
   }

   public static boolean onRenderArmWithItemHead(
      ItemInHandRenderer renderer,
      AbstractClientPlayer player,
      float f,
      float f2,
      InteractionHand hand,
      float f3,
      ItemStack stack,
      float f4,
      PoseStack matrices,
      SubmitNodeCollector nodeCollector,
      int light
   ) {
      if (!ready() || player.isScoping()) {
         return false;
      }
      OldHitting oh = Southside.INSTANCE.getModuleManager().getModule(OldHitting.class);
      Minecraft mc = McAccess.getObject(ItemInHandRenderer.class, renderer, "minecraft");
      ItemStack offHandItem = McAccess.getObject(ItemInHandRenderer.class, renderer, "offHandItem");
      boolean isMain = hand == InteractionHand.MAIN_HAND;
      HumanoidArm arm = isMain ? player.getMainArm() : player.getMainArm().getOpposite();
      boolean isRight = arm == HumanoidArm.RIGHT;
      int sign = isRight ? 1 : -1;

      matrices.pushPose();
      if (stack.isEmpty()) {
         if (isMain && !player.isInvisible()) {
            McAccess.invoke(ItemInHandRenderer.class, renderer, "renderPlayerArm",
               new Class<?>[]{PoseStack.class, SubmitNodeCollector.class, int.class, float.class, float.class, HumanoidArm.class},
               matrices, nodeCollector, light, f4, f3, arm);
         }
      } else if (stack.has(DataComponents.MAP_ID)) {
         if (isMain && offHandItem != null && offHandItem.isEmpty()) {
            McAccess.invoke(ItemInHandRenderer.class, renderer, "renderTwoHandedMap",
               new Class<?>[]{PoseStack.class, SubmitNodeCollector.class, int.class, float.class, float.class, float.class},
               matrices, nodeCollector, light, f2, f4, f3);
         } else {
            McAccess.invoke(ItemInHandRenderer.class, renderer, "renderOneHandedMap",
               new Class<?>[]{PoseStack.class, SubmitNodeCollector.class, int.class, float.class, HumanoidArm.class, float.class, ItemStack.class},
               matrices, nodeCollector, light, f4, arm, f3, stack);
         }
      } else {
         if (stack.is(Items.CROSSBOW)) {
            applyCrossbowTransform(renderer, player, hand, stack, f, f3, f4, matrices, arm);
         } else if (shouldRenderLegacyBlocking(mc, player, isMain, stack, oh)) {
            oh.render(matrices, sign, f4, f3, arm);
         } else {
            if (oh.isEnabled() && isMain) {
               matrices.translate(oh.mouseXOffset.getCurrentValue(), oh.mouseYOffset.getCurrentValue(), oh.mouseZOffset.getCurrentValue());
            }
            if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
               applyItemUseTransform(renderer, player, stack, arm, f, f3, f4, matrices, oh);
            } else if (player.isAutoSpinAttack()) {
               applyItemArmTransform(renderer, matrices, arm, f4);
               matrices.translate(sign * -0.4F, 0.8F, 0.3F);
               matrices.mulPose(Axis.YP.rotationDegrees(sign * 65.0F));
               matrices.mulPose(Axis.ZP.rotationDegrees(sign * -85.0F));
            } else {
               applyItemArmTransform(renderer, matrices, arm, f4);
               swingArm(renderer, f3, matrices, sign, arm);
            }
         }
         ItemDisplayContext mode = isRight ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
         renderer.renderItem(player, stack, mode, matrices, nodeCollector, light);
      }
      matrices.popPose();
      return true;
   }

   private static void applyItemArmTransform(ItemInHandRenderer r, PoseStack m, HumanoidArm arm, float equip) {
      McAccess.invoke(ItemInHandRenderer.class, r, "applyItemArmTransform",
         new Class<?>[]{PoseStack.class, HumanoidArm.class, float.class}, m, arm, equip);
   }

   private static void swingArm(ItemInHandRenderer r, float swing, PoseStack m, int sign, HumanoidArm arm) {
      McAccess.invoke(ItemInHandRenderer.class, r, "swingArm",
         new Class<?>[]{float.class, PoseStack.class, int.class, HumanoidArm.class}, swing, m, sign, arm);
   }

   private static boolean hasOffHandProjectileOrPotion(AbstractClientPlayer player) {
      ItemStack off = player.getOffhandItem();
      return !off.isEmpty() && (
         off.getItem() instanceof SnowballItem || off.getItem() instanceof EggItem
            || off.getItem() instanceof EnderpearlItem || off.getItem() instanceof ExperienceBottleItem
            || off.getItem() instanceof PotionItem || off.getItem() instanceof LingeringPotionItem
            || off.getItem() instanceof SplashPotionItem
      );
   }

   private static boolean shouldRenderLegacyBlocking(Minecraft mc, AbstractClientPlayer player, boolean isMain, ItemStack stack, OldHitting oh) {
      boolean hasProj = hasOffHandProjectileOrPotion(player);
      boolean mainEat = player.getMainHandItem().getUseAnimation() == ItemUseAnimation.EAT || player.getMainHandItem().getUseAnimation() == ItemUseAnimation.DRINK;
      boolean offEat = player.getOffhandItem().getUseAnimation() == ItemUseAnimation.EAT || player.getOffhandItem().getUseAnimation() == ItemUseAnimation.DRINK;
      boolean flag4 = false;
      if (isMain) {
         flag4 = HeldItemAnimationGuard.isValid()
            || (mc != null && mc.options.keyUse.isDown()
               && player.containerMenu == player.inventoryMenu
               && !hasProj
               && (!mainEat || player.getUsedItemHand() != InteractionHand.MAIN_HAND)
               && (!offEat || player.getUsedItemHand() != InteractionHand.OFF_HAND));
      }
      boolean isSword = stack.is(ItemTags.SWORDS) || (oh.axeItemTransform.getValue() && stack.getItem() instanceof AxeItem);
      return oh.isEnabled() && isSword && flag4;
   }

   private static void applyChargeShake(PoseStack matrices, float f, float f2) {
      if (f2 > 0.1F) {
         float f4 = Mth.sin((f - 0.1F) * 1.3F) * (f2 - 0.1F);
         matrices.translate(0.0F, f4 * 0.004F, 0.0F);
      }
   }

   private static void applyCrossbowTransform(ItemInHandRenderer r, AbstractClientPlayer player, InteractionHand hand, ItemStack stack, float f, float f2, float f3, PoseStack matrices, HumanoidArm arm) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      boolean charged = CrossbowItem.isCharged(stack);
      if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
         applyItemArmTransform(r, matrices, arm, f3);
         matrices.translate(n * -0.4785682F, -0.094387F, 0.05731531F);
         matrices.mulPose(Axis.XP.rotationDegrees(-11.935F));
         matrices.mulPose(Axis.YP.rotationDegrees(n * 65.3F));
         matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
         float f4 = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
         float f5 = Math.min(1.0F, f4 / CrossbowItem.getChargeDuration(stack, player));
         applyChargeShake(matrices, f4, f5);
         matrices.translate(0.0F, 0.0F, f5 * 0.04F);
         matrices.scale(1.0F, 1.0F, 1.0F + f5 * 0.2F);
         matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
      } else {
         applyItemArmTransform(r, matrices, arm, f3);
         swingArm(r, f2, matrices, n, arm);
         if (charged && f2 < 0.001F && hand == InteractionHand.MAIN_HAND) {
            matrices.translate(n * -0.641864F, 0.0F, 0.0F);
            matrices.mulPose(Axis.YP.rotationDegrees(n * 10.0F));
         }
      }
   }

   private static void applyItemUseTransform(ItemInHandRenderer r, AbstractClientPlayer player, ItemStack stack, HumanoidArm arm, float f, float f2, float f3, PoseStack matrices, OldHitting oh) {
      int n = arm == HumanoidArm.RIGHT ? 1 : -1;
      ItemUseAnimation anim = stack.getUseAnimation();
      if (anim == ItemUseAnimation.NONE) {
         applyItemArmTransform(r, matrices, arm, f3);
      } else if (anim == ItemUseAnimation.EAT || anim == ItemUseAnimation.DRINK) {
         boolean enabled = oh.isEnabled();
         if (enabled && f2 != 0.0F) {
            matrices.translate(n * 0.56, -0.52 + f3 * -0.6, -0.72);
            float f4 = Mth.sin(f2 * f2 * (float) Math.PI);
            matrices.mulPose(Axis.YN.rotationDegrees(f4 * 20.0F));
            matrices.mulPose(Axis.ZN.rotationDegrees(f4 * 20.0F));
            matrices.mulPose(Axis.XN.rotationDegrees(f4 * 80.0F));
            matrices.translate(-0.8F, 0.2F, 0.0F);
            matrices.mulPose(Axis.YP.rotationDegrees(30.0F));
            matrices.mulPose(Axis.XP.rotationDegrees(-80.0F));
            matrices.mulPose(Axis.YP.rotationDegrees(60.0F));
            matrices.scale(1.4F, 1.4F, 1.4F);
         } else {
            McAccess.invoke(ItemInHandRenderer.class, r, "applyEatTransform",
               new Class<?>[]{PoseStack.class, float.class, HumanoidArm.class, ItemStack.class, Player.class},
               matrices, f, arm, stack, player);
            applyItemArmTransform(r, matrices, arm, f3);
            if (enabled) {
               float s1 = Mth.sin(f2 * f2 * (float) Math.PI);
               float s2 = Mth.sin(Mth.sqrt(f2) * (float) Math.PI);
               matrices.mulPose(Axis.YP.rotationDegrees(s1 * -20.0F));
               matrices.mulPose(Axis.ZP.rotationDegrees(s2 * -20.0F));
               matrices.mulPose(Axis.XP.rotationDegrees(s2 * -80.0F));
            }
         }
      } else if (anim == ItemUseAnimation.BLOCK) {
         applyItemArmTransform(r, matrices, arm, f3);
         if (!(stack.getItem() instanceof ShieldItem)) {
            matrices.translate(n * -0.14142136F, 0.08F, 0.14142136F);
            matrices.mulPose(Axis.XP.rotationDegrees(-102.25F));
            matrices.mulPose(Axis.YP.rotationDegrees(n * 13.365F));
            matrices.mulPose(Axis.ZP.rotationDegrees(n * 78.05F));
         }
      } else if (anim == ItemUseAnimation.BOW) {
         applyItemArmTransform(r, matrices, arm, f3);
         matrices.translate(n * -0.2785682F, 0.18344387F, 0.15731531F);
         matrices.mulPose(Axis.XP.rotationDegrees(-13.935F));
         matrices.mulPose(Axis.YP.rotationDegrees(n * 35.3F));
         matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
         float dur = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
         float p = dur / 20.0F;
         p = Math.min(1.0F, (p * p + p * 2.0F) / 3.0F);
         applyChargeShake(matrices, dur, p);
         matrices.translate(0.0F, 0.0F, p * 0.04F);
         matrices.scale(1.0F, 1.0F, 1.0F + p * 0.2F);
         matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
      } else if (anim == ItemUseAnimation.SPEAR) {
         applyItemArmTransform(r, matrices, arm, f3);
         matrices.translate(n * -0.5F, 0.7F, 0.1F);
         matrices.mulPose(Axis.XP.rotationDegrees(-55.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(n * 35.3F));
         matrices.mulPose(Axis.ZP.rotationDegrees(n * -9.785F));
         float dur = stack.getUseDuration(player) - (player.getUseItemRemainingTicks() - f + 1.0F);
         float p = Math.min(1.0F, dur / 10.0F);
         applyChargeShake(matrices, dur, p);
         matrices.translate(0.0F, 0.0F, p * 0.2F);
         matrices.scale(1.0F, 1.0F, 1.0F + p * 0.2F);
         matrices.mulPose(Axis.YN.rotationDegrees(n * 45.0F));
      } else if (anim == ItemUseAnimation.BRUSH) {
         McAccess.invoke(ItemInHandRenderer.class, r, "applyBrushTransform",
            new Class<?>[]{PoseStack.class, float.class, HumanoidArm.class, Player.class}, matrices, f, arm, player);
      } else if (anim == ItemUseAnimation.BUNDLE) {
         applyItemArmTransform(r, matrices, arm, f3);
         swingArm(r, f2, matrices, n, arm);
      }
   }

   // ---- Camera hooks ----

   public static void updateMotionCamera(Camera cam, Level level, Entity entity, boolean thirdPerson) {
      motionCameraDistance = -1.0F;
      Minecraft mc = Minecraft.getInstance();
      if (!ready() || mc == null || mc.gameRenderer == null || cam != mc.gameRenderer.getMainCamera()) return;
      MotionCamera mcMod = Southside.INSTANCE.getModuleManager().getModule(MotionCamera.class);
      if (mcMod != null && mcMod.isEnabled()) {
         if (level == mc.level && entity instanceof LocalPlayer player && player == mc.player && !player.isSleeping()) {
            Vec3 vec = mcMod.computePosition(level, entity, cam.position(), thirdPerson);
            motionCameraDistance = mcMod.getCurrentDistance();
            if (thirdPerson) {
               McAccess.invoke(Camera.class, cam, "setPosition", new Class<?>[]{Vec3.class}, vec);
            } else if (motionCameraDistance > 0.0F) {
               float maxZoom = McAccess.invoke(Camera.class, cam, "getMaxZoom", new Class<?>[]{float.class}, motionCameraDistance);
               McAccess.invoke(Camera.class, cam, "move", new Class<?>[]{float.class, float.class, float.class}, -maxZoom, 0.0F, 0.0F);
            }
         } else {
            mcMod.resetToDefaults();
         }
      }
   }

   public static float applyMotionDistance(float orig) {
      return motionCameraDistance >= 0.0F ? motionCameraDistance : orig;
   }

   public static void resetMotionCamera(Camera cam) {
      motionCameraDistance = -1.0F;
      Minecraft mc = Minecraft.getInstance();
      if (ready() && mc != null && mc.gameRenderer != null && cam == mc.gameRenderer.getMainCamera()) {
         MotionCamera mcMod = Southside.INSTANCE.getModuleManager().getModule(MotionCamera.class);
         if (mcMod != null) mcMod.resetToDefaults();
      }
   }

   public static Float overrideCameraMaxZoom(float f) {
      if (!ready()) return null;
      ViewClip vc = Southside.INSTANCE.getModuleManager().getModule(ViewClip.class);
      if (vc != null && vc.isEnabled()) {
         return f * vc.scale.getValue().floatValue();
      }
      return null;
   }

   // ---- EntityRenderDispatcher / EntityRenderer / LivingEntityRenderer / AvatarRenderer ----

   @SuppressWarnings({"rawtypes", "unchecked"})
   public static boolean onEntityDispatcherSubmitHead(
      EntityRenderDispatcher dispatcher,
      EntityRenderState renderState,
      CameraRenderState cameraRenderState,
      double x,
      double y,
      double z,
      PoseStack matrices,
      SubmitNodeCollector collector
   ) {
      Entity entity = StateStore.getRenderStateEntity(renderState);
      if (entity != null && EntityEditor.shouldReplace(entity)) {
         Map<EntityType<?>, EntityRenderer<?, ?>> renderers = McAccess.getObject(EntityRenderDispatcher.class, dispatcher, "renderers");
         EntityType<?> type = EntityEditor.getEntityType();
         EntityRenderer renderer = renderers != null ? renderers.get(type) : null;
         if (renderer != null) {
            try {
               float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
               renderReplacementEntity(entity, cameraRenderState, x, y, z, pt, matrices, collector, renderer);
               return true;
            } catch (Exception ignored) {
            }
         }
      }
      return false;
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static void renderReplacementEntity(
      Entity entity, CameraRenderState camState, double x, double y, double z, float pt,
      PoseStack matrices, SubmitNodeCollector collector, EntityRenderer renderer
   ) {
      LivingEntityRenderState state = switch (EntityEditor.computeInt()) {
         case 1 -> new SheepRenderState();
         case 2 -> new WolfRenderState();
         case 3 -> new CamelRenderState();
         case 4 -> new DonkeyRenderState();
         case 5 -> new CreeperRenderState();
         case 6 -> new SkeletonRenderState();
         case 7 -> new ZombieRenderState();
         case 8 -> new LivingEntityRenderState();
         case 9 -> new IronGolemRenderState();
         default -> new PigRenderState();
      };
      state.x = Mth.lerp(pt, entity.xOld, entity.getX());
      state.y = Mth.lerp(pt, entity.yOld, entity.getY());
      state.z = Mth.lerp(pt, entity.zOld, entity.getZ());
      state.isInvisible = entity.isInvisible();
      state.ageInTicks = entity.tickCount + pt;
      state.boundingBoxWidth = entity.getBbWidth();
      state.boundingBoxHeight = entity.getBbHeight();
      state.eyeHeight = entity.getEyeHeight();
      state.distanceToCameraSq = entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().position());
      state.isDiscrete = entity.isDiscrete();
      state.displayFireAnimation = entity.displayFireAnimation();
      if (entity instanceof LivingEntity living) {
         state.bodyRot = Mth.rotLerp(pt, living.yBodyRotO, living.yBodyRot);
         state.yRot = Mth.rotLerp(pt, living.yRotO, living.getYRot());
         state.xRot = Mth.lerp(pt, living.xRotO, living.getXRot());
         state.scale = living.getScale();
         state.ageScale = 1.0F;
         state.isBaby = living.isBaby();
         state.hasRedOverlay = living.hurtTime > 0;
         state.deathTime = living.deathTime;
         state.walkAnimationPos = living.walkAnimation.speed(pt);
         state.walkAnimationSpeed = living.walkAnimation.position(pt);
         state.isInWater = living.isInWater();
      } else {
         state.bodyRot = Mth.rotLerp(pt, entity.yRotO, entity.getYRot());
         state.yRot = state.bodyRot;
         state.xRot = Mth.lerp(pt, entity.xRotO, entity.getXRot());
         state.scale = 1.0F;
         state.ageScale = 1.0F;
      }
      if (entity instanceof Player player) {
         String name = player.getGameProfile() != null ? player.getGameProfile().name() : player.getDisplayName().getString();
         state.nameTag = Component.literal(name);
      } else {
         state.nameTag = entity.getType().getDescription();
      }
      state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(pt));
      matrices.pushPose();
      try {
         Vec3 offset = renderer.getRenderOffset(state);
         matrices.translate(x + offset.x(), y + offset.y(), z + offset.z());
         renderer.submit(state, matrices, collector, camState);
         matrices.translate(-offset.x(), -offset.y(), -offset.z());
      } finally {
         matrices.popPose();
      }
   }

   public static void onExtractEntityRenderStateTail(Entity entity, EntityRenderState state) {
      StateStore.setRenderStateEntity(state, entity);
   }

   public static boolean onSubmitNameTagHead(EntityRenderState state, PoseStack matrices) {
      if (!ready()) return false;
      ModuleManager mm = Southside.INSTANCE.getModuleManager();
      Entity entity = StateStore.getRenderStateEntity(state);
      NoRender nr = mm.getModule(NoRender.class);
      if (entity instanceof ArmorStand && nr != null && nr.isEnabled() && nr.noArmorStands.getValue()) {
         return true;
      }
      NameTags nt = mm.getModule(NameTags.class);
      if (nt != null && nt.isEnabled() && nt.hideVanillaName.getValue() && entity instanceof Player) {
         return true;
      }
      LineBreakFormattor lbf = mm.getModule(LineBreakFormattor.class);
      return state.nameTag != null && lbf != null
         && lbf.renderMultilineLabel(state, state.nameTag, matrices, Minecraft.getInstance().renderBuffers().bufferSource(), state.lightCoords);
   }

   public static void onExtractLivingRenderStateTail(LivingEntity entity, LivingEntityRenderState state, float pt) {
      if (IMinecraft.mc.player != null && entity == IMinecraft.mc.player && state instanceof AvatarRenderState avatar) {
         RotationManager.performActionAlt(avatar, pt);
         RotationManager.performAction(avatar, pt);
         RotationManager.performActionEx(avatar, pt);
      }
   }

   public static void onAvatarScaleReturn(AvatarRenderState state, PoseStack matrices) {
      if (!ready()) return;
      RainLove rl = Southside.INSTANCE.getModuleManager().getModule(RainLove.class);
      if (rl != null && rl.isEnabled()) {
         rl.render(state, matrices);
      }
   }

   @SuppressWarnings("unchecked")
   public static void onAvatarRendererInitReturn(AvatarRenderer<?> renderer) {
      try {
         List<?> layers = McAccess.getObject(LivingEntityRenderer.class, renderer, "layers");
         if (layers != null) {
            for (Object l : layers) {
               if (l instanceof WingsFeatureRenderer) return;
            }
         }
         McAccess.invoke(LivingEntityRenderer.class, renderer, "addLayer", new Class<?>[]{RenderLayer.class},
            new WingsFeatureRenderer((RenderLayerParent<AvatarRenderState, PlayerModel>) renderer));
      } catch (Throwable ignored) {
      }
   }

   public static void attachWingsToExistingAvatarRenderers() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) return;
      EntityRenderDispatcher erd = mc.getEntityRenderDispatcher();
      if (erd == null) return;
      for (String field : new String[]{"playerRenderers", "mannequinRenderers"}) {
         try {
            Map<?, ?> map = McAccess.getObject(EntityRenderDispatcher.class, erd, field);
            if (map != null) {
               for (Object v : map.values()) {
                  if (v instanceof AvatarRenderer<?> ar) {
                     onAvatarRendererInitReturn(ar);
                  }
               }
            }
         } catch (Throwable ignored) {
         }
      }
   }

   public static boolean shouldCancelAvatarNameTag(AvatarRenderState state) {
      return IslandVisitorEntity.isKeyDown(state.id);
   }

   // ---- Armor, ItemEntity, FishingHook, PlayerModel, ItemTransform ----

   public static boolean shouldCancelArmor() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.isEnabled() && nr.armor.getValue();
   }

   public static boolean onItemEntitySubmitHead(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector) {
      if (!ready()) return false;
      RenderStateEvent ev = (RenderStateEvent) Southside.INSTANCE.getEventBus()
         .postCancellableEvent(RenderStateEvent.getRenderStateEvent(state, matrices, collector, state.lightCoords));
      return ev.isCancelled();
   }

   public static boolean shouldCancelFishingHook() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.fishingHook.getValue();
   }

   public static void onPlayerModelSetupAnimTail(PlayerModel model, AvatarRenderState state) {
      if (IslandVisitorEntity.isKeyDown(state.id)) {
         leanUpperPart(model.body);
         leanUpperPart(model.head);
         leanUpperPart(model.leftArm);
         leanUpperPart(model.rightArm);
         model.body.xRot = -0.16F;
         model.leftArm.zRot = -0.08F;
         model.rightArm.zRot = 0.08F;
         model.leftArm.xRot = 0.28F;
         model.rightArm.xRot = 0.28F;
         float f = (float) Math.sin((float) (System.currentTimeMillis() % 40000L) * 0.0016F) * 0.035F;
         model.leftLeg.xRot = -0.7F + f;
         model.rightLeg.xRot = -0.7F - f;
         model.leftLeg.yRot = (float) (-Math.PI / 10);
         model.rightLeg.yRot = (float) (Math.PI / 10);
         model.leftLeg.zRot = -0.07853982F;
         model.rightLeg.zRot = 0.07853982F;
      }
   }

   private static void leanUpperPart(ModelPart part) {
      float f = part.y - 12.0F;
      float pz = part.z;
      part.y = 12.0F + f * SEATED_LEAN_COS - pz * SEATED_LEAN_SIN;
      part.z = f * SEATED_LEAN_SIN + pz * SEATED_LEAN_COS;
   }

   public static boolean onItemTransformApplyHead(ItemTransform self, boolean leftHand) {
      if (!ready()) return false;
      TransformationEvent ev = (TransformationEvent) Southside.INSTANCE.getEventBus()
         .postCancellableEvent(TransformationEvent.getTransformationEvent(self, leftHand, null));
      return ev.isCancelled();
   }

   // ---- BossBar, FullBright, Fog, Biome, Particle, CloudRenderer, Language/ClientLanguage ----

   public static boolean shouldCancelBossBar() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.isEnabled() && nr.bossbar.getValue();
   }

   public static float modifyLightGamma(float orig) {
      if (ready()) {
         FullBright fb = Southside.INSTANCE.getModuleManager().getModule(FullBright.class);
         if (fb != null && fb.isEnabled()) return 114514.0F;
      }
      return orig;
   }

   public static boolean shouldCancelBlindnessFog() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.isEnabled() && nr.blindness.getValue();
   }

   public static Biome.Precipitation modifyBiomePrecipitation(Biome.Precipitation orig) {
      if (WorldManager.activeValue) return Biome.Precipitation.SNOW;
      if (WorldManager.activeData) return Biome.Precipitation.RAIN;
      return orig;
   }

   public static boolean modifyBiomeHasPrecipitation(boolean orig) {
      return (WorldManager.activeValue || WorldManager.activeData) ? true : orig;
   }

   public static boolean modifyBiomeWarmEnough(boolean orig) {
      return WorldManager.activeValue ? false : orig;
   }

   public static boolean shouldCancelParticle(Particle p) {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      if (nr != null && nr.isEnabled()) {
         if (nr.explosions.getValue() && p instanceof HugeExplosionParticle) return true;
         if (nr.breakParticles.getValue() && p instanceof TerrainParticle) return true;
         if (nr.flowerRocket.getValue() && (p instanceof Starter || p instanceof OverlayParticle)) return true;
      }
      return false;
   }

   public static boolean onCloudBuildMeshHead(CloudRenderer cr, ByteBuffer buffer, int cellX, int cellZ, boolean fancy, int size) {
      if (!fancy && BrokenClouds.isValidEx()) {
         CloudRenderer.TextureData texture = McAccess.getObject(CloudRenderer.class, cr, "texture");
         if (texture != null) {
            long[] cells = texture.cells();
            int width = texture.width();
            int height = texture.height();
            Class<?>[] params = new Class<?>[]{ByteBuffer.class, int.class, int.class, Direction.class, int.class};
            for (int z = -size; z <= size; z++) {
               long cell = cells[Math.floorMod(cellZ + z, height) * width];
               if (cell != 0L) {
                  for (int x = -size; x <= size; x++) {
                     if (x * x + z * z <= size * size) {
                        McAccess.invoke(CloudRenderer.class, cr, "encodeFace", params, buffer, x, z, Direction.DOWN, 32);
                     }
                  }
               }
            }
            return true;
         }
      }
      return false;
   }

   public static List<FormattedCharSequence> wrapLanguageVisualOrderList(List<FormattedCharSequence> orig) {
      if (orig == null) return null;
      List<FormattedCharSequence> list = new ArrayList<>(orig.size());
      for (FormattedCharSequence seq : orig) {
         list.add(seq != null ? new VIPList.Class5481Impl(seq) : null);
      }
      return list;
   }

   public static FormattedCharSequence wrapClientLanguageVisualOrder(FormattedCharSequence orig) {
      return orig != null ? new VIPList.Class5481Impl(orig) : null;
   }
}
