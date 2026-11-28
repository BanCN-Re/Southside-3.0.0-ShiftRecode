package dev.southside.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.gui.screens.RealmsGenericErrorScreen;
import dev.southside.Southside;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.MinecraftClientEvent;
import dev.southside.event.events.PreTickEvent;
import dev.southside.event.events.DisconnectEvent;
import dev.southside.event.events.PhaseEvent;
import dev.southside.event.events.RenderStageEvent;
import dev.southside.event.events.ScreenEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.InteractionStateFlags;
import dev.southside.utils.TimerSpeedManager;
import dev.southside.utils.ItemUseDispatcher;
import dev.southside.utils.CustomMenuController;
import dev.southside.utils.PingSpoofManager;
import dev.southside.utils.IMinecraftClientExt;
import dev.southside.utils.ClientTickEvent;
import dev.southside.utils.ServerPacketManager;
import dev.southside.utils.RotationManager;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.BlockLookUtils;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.DeltaTracker.Timer;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.tutorial.Tutorial;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.PotionItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MixinMinecraftClient implements IMinecraftClientExt {
   @Shadow
   public Screen screen;
   @Final
   @Shadow
   private static Logger LOGGER;
   @Shadow
   public int missTime;
   @Shadow
   public int rightClickDelay;
   @Shadow
   @Final
   private Window window;
   @Shadow
   Thread gameThread;
   @Shadow
   private boolean clientLevelTeardownInProgress;
   @Shadow
   public boolean noRender;
   @Final
   @Shadow
   private SoundManager soundManager;
   @Shadow
   @Nullable
   public LocalPlayer player;
   @Shadow
   @Nullable
   public HitResult hitResult;
   @Shadow
   @Final
   public Options options;
   @Shadow
   @Final
   public Timer deltaTracker;
   @Shadow
   @Final
   public GameRenderer gameRenderer;
   @Shadow
   @Final
   public LevelRenderer levelRenderer;
   @Shadow
   @Final
   public Gui gui;
   @Shadow
   @Final
   private static Component SOCIAL_INTERACTIONS_NOT_AVAILABLE;
   @Shadow
   @Final
   private GameNarrator narrator;
   @Shadow
   @Nullable
   private TutorialToast socialInteractionsToast;
   @Shadow
   @Final
   private Tutorial tutorial;
   @Shadow
   @Nullable
   public MultiPlayerGameMode gameMode;
   @Shadow
   @Nullable
   private Overlay overlay;
   @Shadow
   @Final
   public MouseHandler mouseHandler;
   @Shadow
   @Nullable
   public ClientLevel level;
   @Unique
   private AtomicBoolean screenCloseFlag;
   @Unique
   private AtomicBoolean tickObserved;
   @Unique
   private AtomicInteger initialTickCount;

   @Inject(method = "runTick", at = @At("HEAD"))
   private void beginTextInputFrame(boolean flag, CallbackInfo ci) {
      ImeOverlayManager.INSTANCE.performAction();
   }

   @Inject(method = "runTick", at = @At("RETURN"))
   private void endTextInputFrame(boolean flag, CallbackInfo ci) {
      ImeOverlayManager.INSTANCE.performActionEx();
   }

   @Inject(method = "setScreen", at = @At("RETURN"))
   private void updateTextInputScreen(Screen screen, CallbackInfo ci) {
      ImeOverlayManager.INSTANCE.performActionAlt();
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void closeTextInput(CallbackInfo ci) {
      ImeOverlayManager.INSTANCE.performActionSafe();
      try {
         if (Southside.INSTANCE != null) {
            Southside.INSTANCE.performAction();
         }
      } catch (Exception e) {
         Southside.LOGGER.error("Unexpected error in MixinMinecraftClient", e);
      }
   }

   @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
   public void onDoItemUseHead(CallbackInfo ci) {
      ci.cancel();
      ItemUseDispatcher.performAction();
   }

   @Redirect(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleKeybinds()V")
   )
   private void redirectTick(Minecraft client) {
   }

   @Shadow
   public void setScreen(@Nullable Screen screen) {
   }

   @Inject(method = "<init>(Lnet/minecraft/client/main/GameConfig;)V", at = @At("TAIL"))
   public void onInitTail(GameConfig runArgs, CallbackInfo ci) {
      Southside.INSTANCE.performActionEx();
   }

   @ModifyVariable(
      method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", shift = Shift.AFTER),
      ordinal = 0,
      argsOnly = true
   )
   private Screen modifySetScreen(Screen screen) {
      return CustomMenuController.getScreen(this.screen, screen);
   }

   @Shadow
   public abstract Window getWindow();

   @Inject(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V", shift = Shift.BEFORE)
   )
   public void onTickInvoke2(CallbackInfo ci) {
      if (Minecraft.getInstance().player != null) {
         BlockLookUtils.vector = Minecraft.getInstance().player.getEyePosition();
      }

      RotationManager.updateRotations();
   }

   @Inject(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;)V", at = @At("HEAD"))
   public void onSetWorldHead(ClientLevel world2, CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new ClientWorldEvent(world2));
      MovementUtils.active = false;
      PingSpoofManager.linkedBlockingQueue.clear();
      ServerPacketManager.clear();
   }

   @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
   private void onSetScreenHead(Screen screen, CallbackInfo ci) {
      Screen currentScreen2 = this.screen;
      if (screen == null
         && !(currentScreen2 instanceof CreateWorldScreen)
         && !(currentScreen2 instanceof JoinMultiplayerScreen)
         && !(currentScreen2 instanceof SafetyScreen)
         && !(currentScreen2 instanceof RealmsMainScreen)
         && !(currentScreen2 instanceof OptionsScreen)
         && !(currentScreen2 instanceof RealmsGenericErrorScreen)) {
         if (this.screenCloseFlag == null) {
            this.screenCloseFlag = new AtomicBoolean(true);
         }

         if (!this.screenCloseFlag.get()) {
            this.screenCloseFlag.set(true);
         }
      }

      if (((ScreenEvent)Southside.INSTANCE.getEventBus().postCancellable(new ScreenEvent(screen))).isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(
      method = "handleKeybinds()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0, shift = Shift.BEFORE),
      cancellable = true
   )
   private void onHandleInputEventsInvoke2(CallbackInfo ci) {
      if (Southside.INSTANCE != null && Southside.INSTANCE.getEventBus() != null) {
         PreTickEvent preTickEvent = new PreTickEvent();
         Southside.INSTANCE.getEventBus().postCancellable(preTickEvent);
         if (preTickEvent.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Inject(at = @At("HEAD"), method = "destroy()V")
   private void onStopHead(CallbackInfo ci) {
      // Shutdown cleanup is deferred to close() so disconnectWithProgressScreen() can render its final frames safely.
   }

   @Shadow
   public abstract boolean isSingleplayer();

   @Shadow
   @Nullable
   public abstract ClientPacketListener getConnection();

   @Override
   public boolean hasTicked() {
      return this.tickObserved.get();
   }

   @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
   private void onDisconnectHead(Screen screen, boolean flag, CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new DisconnectEvent());
   }

   @Shadow
   protected abstract void pickBlock();

   @Inject(method = "tick()V", at = @At("TAIL"))
   public void onTickTail(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new StateEvent(Stage.POST));
      InteractionStateFlags.active = false;
      InteractionStateFlags.activeValue = false;
   }

   @Inject(
      method = "handleKeybinds()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", shift = Shift.AFTER, ordinal = 0)
   )
   private void onHandleInputEventsInvoke(CallbackInfo ci) {
      if (!this.player.isPassenger() && this.hitResult != null && Southside.INSTANCE.getModuleManager().getModule(OldHitting.class).isEnabled()) {
         ItemUseAnimation useAction = this.player.getUseItem().getUseAnimation();
         boolean flag = this.player.getUseItem().is(ItemTags.SWORDS)
            || useAction.equals(ItemUseAnimation.EAT)
            || useAction.equals(ItemUseAnimation.BOW)
            || this.player.getUseItem().getItem() instanceof PotionItem;
         if (flag && this.options.keyAttack.isDown() && this.hitResult.getType() == Type.BLOCK) {
            this.player.swing(InteractionHand.MAIN_HAND, false);
         }
      }
   }

   @Shadow
   protected abstract boolean startAttack();

   @Inject(
      method = "runTick(Z)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V",
         shift = Shift.BEFORE
      )
   )
   public void beforeGameRendererRender(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new RenderStageEvent(Stage.PRE, this.deltaTracker.getGameTimeDeltaPartialTick(false)));
   }

   @Override
   public boolean getScreenCloseFlag() {
      return this.screenCloseFlag.get();
   }

   @Shadow
   @Nullable
   public abstract Entity getCameraEntity();

   @Override
   public void setAttackCooldown(int n) {
      this.missTime = n;
   }

   @Shadow
   protected abstract void continueAttack(boolean flag);

   @Inject(
      method = "runTick(Z)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = Shift.AFTER)
   )
   public void afterFramebufferDraw(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new PhaseEvent(Stage.POST));
   }

   @Inject(
      method = "tick()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;handleKeybinds()V", shift = Shift.BEFORE)
   )
   public void beforeInputTick(CallbackInfo ci) {
      ServerPacketManager.performActionEx();
      Southside.INSTANCE.getEventBus().postCancellable(new MinecraftClientEvent());
   }

   @Inject(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/MusicManager;tick()V"))
   public void onTickInvoke(CallbackInfo ci) {
      if (this.tickObserved == null) {
         this.tickObserved = new AtomicBoolean(false);
      }

      if (this.initialTickCount == null) {
         this.initialTickCount = new AtomicInteger(0);
      }

      if (!this.tickObserved.get()) {
         this.tickObserved.set(true);
      }

      if (this.initialTickCount.get() <= 50) {
         this.initialTickCount.getAndIncrement();
      }
   }

   @Inject(
      method = "runTick(Z)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runAllTasks()V", shift = Shift.BEFORE)
   )
   private void beforeRenderTaskRun(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().postCancellable(new ClientTickEvent());
   }

   @Shadow
   public void updateTitle() {
   }

   @Inject(
      method = "runTick(Z)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V",
         shift = Shift.AFTER
      )
   )
   public void afterGameRendererRender(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new RenderStageEvent(Stage.POST, this.deltaTracker.getGameTimeDeltaPartialTick(false)));
   }

   @Inject(
      method = "runTick(Z)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V", shift = Shift.BEFORE)
   )
   public void beforeFramebufferDraw(CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().dispatch(new PhaseEvent(Stage.PRE));
   }

   @Override
   public void attack() {
      this.startAttack();
   }

   @Inject(method = "createTitle()Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
   private void onGetWindowTitleReturn(CallbackInfoReturnable<String> cir) {
      cir.setReturnValue("southside.exe - " + Southside.labelValue);
   }

   @Inject(method = "tick()V", at = @At("HEAD"))
   public void onTickHead(CallbackInfo ci) {
      TimerSpeedManager.setTimerSpeed(1.0F);
      Southside.INSTANCE.getEventBus().dispatch(new StateEvent(Stage.PRE));
      PingSpoofManager.performActionEx();
      ServerPacketManager.performActionAlt();
   }

   @Override
   public void setScreenCloseFlag(boolean flag) {
      this.screenCloseFlag.set(flag);
   }

   @Override
   public int getInitialTickCount() {
      return this.initialTickCount.get();
   }
}
