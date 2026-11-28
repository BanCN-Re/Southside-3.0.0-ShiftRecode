package dev.southside.mixin.hud;

import dev.southside.Southside;
import dev.southside.module.impl.render.HUD;
import dev.southside.module.impl.render.NoRender;
import dev.southside.module.impl.render.ScoreBoard;
import dev.southside.utils.SmoothEasing;
import dev.southside.utils.OneConfigFonts;
import dev.southside.utils.NanoVGHelper;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.render.jello.animation.Easing;
import net.minecraft.util.Util;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class MixinInGameHud {
   @Shadow
   @Final
   private static Identifier HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE;
   @Shadow
   @Final
   private static Identifier HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_EMPTY_HUNGER_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_HALF_HUNGER_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_FULL_HUNGER_SPRITE;
   @Shadow
   @Final
   private static Identifier AIR_POPPING_SPRITE;
   @Shadow
   @Final
   private static Identifier ARMOR_EMPTY_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_EMPTY_SPRITE;
   @Shadow
   @Final
   private static Identifier ARMOR_FULL_SPRITE;
   @Shadow
   @Final
   private static Identifier ARMOR_HALF_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_HALF_SPRITE;
   @Shadow
   @Final
   private static Identifier FOOD_FULL_SPRITE;
   @Shadow
   @Final
   private static Identifier AIR_SPRITE;
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private RandomSource random;
   @Shadow
   private long healthBlinkTime;
   @Shadow
   private int tickCount;
   @Shadow
   private int lastHealth;
   @Shadow
   private long lastHealthTime;
   @Shadow
   private int displayHealth;
   @Unique
   private SmoothEasing hotbarSelectionAnimation;

   @Shadow
   private LivingEntity getPlayerVehicleWithHealth() {
      return null;
   }

   @Shadow
   protected abstract void renderSlot(GuiGraphics context, int n, int n2, DeltaTracker renderTickCounter, Player player, ItemStack stack, int n3);

   @Shadow
   private void renderHearts(
      GuiGraphics context, Player player, int n, int n2, int n3, int n4, float f, int n5, int n6, int n7, boolean flag
   ) {
   }

   @Inject(
      method = "renderEffects(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   public void onRenderStatusEffectOverlayHead(GuiGraphics context, DeltaTracker renderTickCounter, CallbackInfo ci) {
      NoRender noRender = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      if (noRender.isEnabled() && noRender.vanillaEffects.getValue()) {
         ci.cancel();
      }
   }

   @Unique
   private void renderCustomHotbar(GuiGraphics context, DeltaTracker renderTickCounter) {
      if (this.hotbarSelectionAnimation == null) {
         this.hotbarSelectionAnimation = new SmoothEasing(Easing.EASE_IN_SINE, 150L);
      }

      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      Player cameraPlayer = this.getCameraPlayer();
      if (cameraPlayer != null) {
         dev.southside.utils.IGameRendererExt.flushGui();
         int n = context.guiWidth() / 2;
         int n2 = n - 99;
         int n3 = context.guiHeight() - 25;
         NanoVGHelper.INSTANCE.performAction(true, l -> NanoVGHelper.INSTANCE.drawRoundedRect(l, n2 - 1, n3 - 1, 200.0F, 24.0F, -1943919834, 6.0F));
         int n4 = n2 + cameraPlayer.getInventory().selected * 22;
         this.hotbarSelectionAnimation.computeDouble(n4);
         NanoVGHelper.INSTANCE.performAction(true, l2 -> {
            NanoVGHelper nvg = NanoVGHelper.INSTANCE;
            float f = hud.hotbarAnimation.getValue() ? (float)this.hotbarSelectionAnimation.getCurrentValue() : n4;
            nvg.drawRoundedRect(l2, f, n3, 22.0F, 22.0F, -1, 4.0F, 0.6F);
         });

         for (int i = 0; i < 9; i++) {
            int n5 = n2 + i * 22 + 3;
            ItemStack stack = (ItemStack)cameraPlayer.getInventory().items.get(i);
            this.renderSlot(context, n5, n3 + 3, renderTickCounter, cameraPlayer, stack, i + 1);
         }

         ItemStack offHandStack = cameraPlayer.getOffhandItem();
         if (!offHandStack.isEmpty()) {
            HumanoidArm opposite = cameraPlayer.getMainArm().getOpposite();
            int n6 = opposite == HumanoidArm.LEFT ? n2 - 24 : n + 99 + 4;
            this.renderSlot(context, n6, n3 + 3, renderTickCounter, cameraPlayer, offHandStack, 10);
         }

         if (this.minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            float attackCooldownProgress = cameraPlayer.getAttackStrengthScale(0.0F);
            if (attackCooldownProgress < 1.0F) {
               int n7 = n3 + 2;
               int n8 = cameraPlayer.getMainArm() == HumanoidArm.RIGHT ? n2 - 22 : n + 99 + 6;
               int n9 = (int)(attackCooldownProgress * 19.0F);
               context.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE, n8, n7, 18, 18);
               context.blitSprite(
                  RenderPipelines.GUI_TEXTURED, HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE, 18, 18, 0, 18 - n9, n8, n7 + 18 - n9, 18, n9
               );
            }
         }
      }
   }

   @Inject(
      method = "renderItemHotbar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   public void onRenderHotbarHead(GuiGraphics context, DeltaTracker renderTickCounter, CallbackInfo ci) {
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud.isEnabled() && hud.hotbar.getValue()) {
         this.renderCustomHotbar(context, renderTickCounter);
         ci.cancel();
      }
   }

   @Shadow
   private int getVehicleMaxHearts(@Nullable LivingEntity living) {
      return 0;
   }

   @Shadow
   private Player getCameraPlayer() {
      return null;
   }

   @Shadow
   private int getVisibleVehicleHeartRows(int n) {
      return 0;
   }

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   private void renderPlayerHealth(GuiGraphics context) {
      Player cameraPlayer = this.getCameraPlayer();
      if (cameraPlayer != null) {
         int n = Mth.ceil(cameraPlayer.getHealth());
         boolean flag = this.healthBlinkTime > this.tickCount && (this.healthBlinkTime - this.tickCount) / 3L % 2L == 1L;
         long now = Util.getMillis();
         if (n < this.lastHealth && cameraPlayer.invulnerableTime > 0) {
            this.lastHealthTime = now;
            this.healthBlinkTime = this.tickCount + 20;
         } else if (n > this.lastHealth && cameraPlayer.invulnerableTime > 0) {
            this.lastHealthTime = now;
            this.healthBlinkTime = this.tickCount + 10;
         }

         if (now - this.lastHealthTime > 1000L) {
            this.lastHealth = n;
            this.displayHealth = n;
            this.lastHealthTime = now;
         }

         this.lastHealth = n;
         int renderHealthValue2 = this.displayHealth;
         this.random.setSeed(this.tickCount * 312871);
         FoodData hungerManager = cameraPlayer.getFoodData();
         int foodLevel = hungerManager.getFoodLevel();
         int n2 = context.guiWidth() / 2 - 91;
         int n3 = context.guiWidth() / 2 + 91;
         int n4 = context.guiHeight() - 39;
         float f = Math.max((float)cameraPlayer.getAttributeValue(Attributes.MAX_HEALTH), Math.max(renderHealthValue2, n));
         int n5 = Mth.ceil(cameraPlayer.getAbsorptionAmount());
         int n6 = Mth.ceil((f + n5) / 2.0F / 10.0F);
         int n7 = Math.max(10 - (n6 - 2), 3);
         int n8 = n4 - (n6 - 1) * n7 - 10;
         HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
         if (hud.hotbar.getValue()) {
            n8 -= 4;
         }

         int n9 = n4 - 10;
         int armor = cameraPlayer.getArmorValue();
         int n10 = -1;
         if (cameraPlayer.hasEffect(MobEffects.REGENERATION)) {
            n10 = this.tickCount % Mth.ceil(f + 5.0F);
         }

         Profiler.get().push("armor");
         if (armor > 0) {
            for (int i = 0; i < 10; i++) {
               int n11 = n2 + i * 8;
               int n12 = i * 2 + 1;
               Identifier id = n12 < armor ? ARMOR_FULL_SPRITE : (n12 == armor ? ARMOR_HALF_SPRITE : ARMOR_EMPTY_SPRITE);
               context.blitSprite(RenderPipelines.GUI_TEXTURED, id, n11, n8, 9, 9);
            }
         }

         Profiler.get().popPush("health");
         if (hud.hotbar.getValue()) {
            n4 -= 4;
         }

         this.renderHearts(context, cameraPlayer, n2, n4, n7, n10, f, n, renderHealthValue2, n5, flag);
         LivingEntity riddenEntity = this.getPlayerVehicleWithHealth();
         int heartCount = this.getVehicleMaxHearts(riddenEntity);
         if (heartCount == 0) {
            Profiler.get().popPush("food");

            for (int j = 0; j < 10; j++) {
               int n13 = n4;
               Identifier id2;
               Identifier id3;
               Identifier id4;
               if (cameraPlayer.hasEffect(MobEffects.HUNGER)) {
                  id2 = FOOD_EMPTY_HUNGER_SPRITE;
                  id3 = FOOD_HALF_HUNGER_SPRITE;
                  id4 = FOOD_FULL_HUNGER_SPRITE;
               } else {
                  id2 = FOOD_EMPTY_SPRITE;
                  id3 = FOOD_HALF_SPRITE;
                  id4 = FOOD_FULL_SPRITE;
               }

               if (cameraPlayer.getFoodData().getSaturationLevel() <= 0.0F && this.tickCount % (foodLevel * 3 + 1) == 0) {
                  n13 = n4 + (this.random.nextInt(3) - 1);
               }

               int n14 = n3 - j * 8 - 9;
               context.blitSprite(RenderPipelines.GUI_TEXTURED, id2, n14, n13, 9, 9);
               if (j * 2 + 1 < foodLevel) {
                  context.blitSprite(RenderPipelines.GUI_TEXTURED, id4, n14, n13, 9, 9);
               } else if (j * 2 + 1 == foodLevel) {
                  context.blitSprite(RenderPipelines.GUI_TEXTURED, id3, n14, n13, 9, 9);
               }
            }

            n9 -= 10;
         }

         Profiler.get().popPush("air");
         int maxAir = cameraPlayer.getMaxAirSupply();
         int n15 = Math.min(cameraPlayer.getAirSupply(), maxAir);
         if (cameraPlayer.isEyeInFluid(FluidTags.WATER) || n15 < maxAir) {
            n9 -= (this.getVisibleVehicleHeartRows(heartCount) - 1) * 10;
            if (hud.hotbar.getValue()) {
               n9 -= 4;
            }

            int n16 = Mth.ceil((n15 - 2) * 10.0 / maxAir);
            int n17 = Mth.ceil(n15 * 10.0 / maxAir) - n16;

            for (int k = 0; k < n16 + n17; k++) {
               Identifier id5 = k < n16 ? AIR_SPRITE : AIR_POPPING_SPRITE;
               context.blitSprite(RenderPipelines.GUI_TEXTURED, id5, n3 - k * 8 - 9, n9, 9, 9);
            }
         }

         Profiler.get().pop();
      }
   }

   @Inject(
      method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void onRenderScoreboardSidebarHead(GuiGraphics context, Objective scoreboardObjective, CallbackInfo ci) {
      if (IMinecraft.mc.level != null) {
         ScoreBoard scoreBoard = Southside.INSTANCE.getModuleManager().getModule(ScoreBoard.class);
         if (scoreBoard.isEnabled()) {
            ci.cancel();
         }
      }
   }

   @Inject(method = "renderContextualInfoBarBackground(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), cancellable = true)
   private void onRenderContextualInfoBarBackground(GuiGraphics context, DeltaTracker deltaTracker, CallbackInfo ci) {
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud.isEnabled() && hud.hotbar.getValue() && this.minecraft.gameMode != null && this.minecraft.gameMode.hasExperience() && this.minecraft.player != null && this.minecraft.player.getXpNeededForNextLevel() > 0) {
         int n = context.guiWidth() / 2 - 91;
         int n2 = (int)(this.minecraft.player.experienceProgress * 183.0F);
         int n3 = context.guiHeight() - 32;
         this.renderCustomExperienceBar(n, n3, n2, this.minecraft.player.experienceLevel);
         ci.cancel();
      }
   }

   @Inject(method = "renderContextualInfoBar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), cancellable = true)
   private void onRenderContextualInfoBar(GuiGraphics context, DeltaTracker deltaTracker, CallbackInfo ci) {
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud.isEnabled() && hud.hotbar.getValue() && this.minecraft.gameMode != null && this.minecraft.gameMode.hasExperience() && this.minecraft.player != null && this.minecraft.player.getXpNeededForNextLevel() > 0) {
         ci.cancel();
      }
   }

   @Inject(method = "renderExperienceLevel(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), cancellable = true)
   private void onRenderExperienceLevel(GuiGraphics context, DeltaTracker deltaTracker, CallbackInfo ci) {
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud.isEnabled() && hud.hotbar.getValue() && this.minecraft.gameMode != null && this.minecraft.gameMode.hasExperience()) {
         ci.cancel();
      }
   }

   @Unique
   private void renderCustomExperienceBar(int n, int n2, int n3, int n4) {
      dev.southside.utils.IGameRendererExt.flushGui();
      NanoVGHelper.INSTANCE.performAction(true, l -> {
         NanoVGHelper.INSTANCE.drawRoundedRect(l, n, n2, 182.0F, 4.0F, -13421773, 1.0F);
         if (n3 > 0) {
            NanoVGHelper.INSTANCE.drawRoundedRect(l, n, n2, n3, 3.0F, -11154347, 1.0F);
         }

         if (n4 > 0) {
            Profiler.get().push("expLevel");
            String text = String.valueOf(n4);
            float textWidth = NanoVGHelper.INSTANCE.getTextWidth(l, text, 9.0F, OneConfigFonts.BOLD);
            float f = n + (182.0F - textWidth) / 2.0F;
            float f2 = n2 - 5;
            NanoVGHelper.INSTANCE.drawTextEx(l, text, f - 1.0F, f2, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, f + 1.0F, f2, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, f, f2 - 1.0F, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, f, f2 + 1.0F, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, f, f2, -11154347, 9.0F, OneConfigFonts.BOLD);
            Profiler.get().pop();
         }
      });
   }

   @Unique
   private void renderVanillaExperienceLevel(GuiGraphics context) {
      if (this.minecraft.player.experienceLevel > 0) {
         Profiler.get().push("expLevel");
         String text = String.valueOf(this.minecraft.player.experienceLevel);
         int n = (context.guiWidth() - this.getFont().width(text)) / 2;
         int n2 = context.guiHeight() - 31 - 4;
         context.drawString(this.getFont(), text, n + 1, n2, 0, false);
         context.drawString(this.getFont(), text, n - 1, n2, 0, false);
         context.drawString(this.getFont(), text, n, n2 + 1, 0, false);
         context.drawString(this.getFont(), text, n, n2 - 1, 0, false);
         context.drawString(this.getFont(), text, n, n2, 8453920, false);
         Profiler.get().pop();
      }
   }

   @Shadow
   public Font getFont() {
      return null;
   }
}
