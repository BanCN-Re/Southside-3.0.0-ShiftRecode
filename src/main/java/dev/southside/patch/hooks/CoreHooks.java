package dev.southside.patch.hooks;

import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.gui.screens.RealmsGenericErrorScreen;
import dev.southside.Southside;
import dev.southside.utils.player.MouseState;
import dev.southside.event.Stage;
import dev.southside.event.events.ButtonEvent;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.DisconnectEvent;
import dev.southside.event.events.EntityAddEvent;
import dev.southside.event.events.EntityRemoveEvent;
import dev.southside.event.events.ForwardEvent;
import dev.southside.event.events.KeyCodeEvent;
import dev.southside.event.events.KeyPressEvent;
import dev.southside.event.events.MinecraftClientEvent;
import dev.southside.event.events.PhaseEvent;
import dev.southside.event.events.PreTickEvent;
import dev.southside.event.events.RenderStageEvent;
import dev.southside.event.events.ScreenEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.gui.ModdedMainMenu;
import dev.southside.module.impl.render.OldHitting;
import dev.southside.patch.DllBootstrap;
import dev.southside.patch.McAccess;
import dev.southside.patch.PayloadResources;
import dev.southside.patch.StateStore;
import dev.southside.render.ImeOverlayManager;
import dev.southside.utils.BlockLookUtils;
import dev.southside.utils.ClientTickEvent;
import dev.southside.utils.InteractionStateFlags;
import dev.southside.utils.ItemUseDispatcher;
import dev.southside.utils.KeyboardInputEvent;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.PingSpoofManager;
import dev.southside.utils.Rotation;
import dev.southside.utils.RotationManager;
import dev.southside.utils.ServerPacketManager;
import dev.southside.utils.TimerSpeedManager;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;

public final class CoreHooks {
   private CoreHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   public static void onMinecraftInitTail() {
      DllBootstrap.ensureClientInitialized();
   }

   public static void onRunTickHead() {
      DllBootstrap.ensureClientInitialized();
      if (ready()) {
         ImeOverlayManager.INSTANCE.performAction();
      }
   }

   public static void onRunTickReturn() {
      if (ready()) {
         ImeOverlayManager.INSTANCE.performActionEx();
      }
   }

   public static void beforeRenderTaskRun() {
      if (ready()) {
         Southside.INSTANCE.getEventBus().postCancellable(new ClientTickEvent());
      }
   }

   public static void beforeGameRendererRender(Minecraft mc) {
      if (ready()) {
         DeltaTracker.Timer timer = McAccess.getObject(Minecraft.class, mc, "deltaTracker");
         float pt = timer != null ? timer.getGameTimeDeltaPartialTick(false) : 0.0F;
         Southside.INSTANCE.getEventBus().dispatch(new RenderStageEvent(Stage.PRE, pt));
      }
   }

   public static void afterGameRendererRender(Minecraft mc) {
      if (ready()) {
         DeltaTracker.Timer timer = McAccess.getObject(Minecraft.class, mc, "deltaTracker");
         float pt = timer != null ? timer.getGameTimeDeltaPartialTick(false) : 0.0F;
         Southside.INSTANCE.getEventBus().dispatch(new RenderStageEvent(Stage.POST, pt));
      }
   }

   public static void beforeFramebufferDraw() {
      if (ready()) {
         Southside.INSTANCE.getEventBus().dispatch(new PhaseEvent(Stage.PRE));
      }
   }

   public static void afterFramebufferDraw() {
      if (ready()) {
         Southside.INSTANCE.getEventBus().dispatch(new PhaseEvent(Stage.POST));
      }
   }

   public static void onCloseHead() {
      try {
         ImeOverlayManager.INSTANCE.performActionSafe();
      } catch (Throwable ignored) {
      }
      try {
         if (Southside.INSTANCE != null) {
            Southside.INSTANCE.performAction();
         }
      } catch (Throwable e) {
         if (Southside.LOGGER != null) {
            Southside.LOGGER.error("Unexpected error in CoreHooks.onCloseHead", e);
         }
      }
   }

   public static void onStartUseItem() {
      ItemUseDispatcher.performAction();
   }

   public static void noopHandleKeybinds(Minecraft mc) {
      // Intentionally redirected to no-op; dispatched via MinecraftClientEvent in beforeHandleKeybinds.
   }

   public static void onTickHead() {
      if (!ready()) return;
      TimerSpeedManager.setTimerSpeed(1.0F);
      Southside.INSTANCE.getEventBus().dispatch(new StateEvent(Stage.PRE));
      PingSpoofManager.performActionEx();
      ServerPacketManager.performActionAlt();
   }

   public static void beforePick() {
      if (!ready()) return;
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null) {
         BlockLookUtils.vector = mc.player.getEyePosition();
      }
      RotationManager.updateRotations();
   }

   public static void beforeHandleKeybinds() {
      if (!ready()) return;
      ServerPacketManager.performActionEx();
      Southside.INSTANCE.getEventBus().postCancellable(new MinecraftClientEvent());
   }

   public static void onMusicTick() {
      if (!StateStore.mcTickObserved.get()) {
         StateStore.mcTickObserved.set(true);
      }
      if (StateStore.mcInitialTickCount.get() <= 50) {
         StateStore.mcInitialTickCount.getAndIncrement();
      }
   }

   public static void onTickTail() {
      if (!ready()) return;
      Southside.INSTANCE.getEventBus().dispatch(new StateEvent(Stage.POST));
      InteractionStateFlags.active = false;
      InteractionStateFlags.activeValue = false;
   }

   public static boolean beforeIsUsingItemInKeybinds() {
      if (!ready()) return false;
      PreTickEvent preTickEvent = new PreTickEvent();
      Southside.INSTANCE.getEventBus().postCancellable(preTickEvent);
      return preTickEvent.isCancelled();
   }

   public static void afterIsUsingItemInKeybinds(Minecraft mc) {
      if (!ready() || Southside.INSTANCE.getModuleManager() == null) return;
      if (mc.player != null
         && !mc.player.isPassenger()
         && mc.hitResult != null
         && Southside.INSTANCE.getModuleManager().getModule(OldHitting.class).isEnabled()) {
         ItemUseAnimation useAction = mc.player.getUseItem().getUseAnimation();
         boolean flag = mc.player.getUseItem().is(ItemTags.SWORDS)
            || useAction.equals(ItemUseAnimation.EAT)
            || useAction.equals(ItemUseAnimation.BOW)
            || mc.player.getUseItem().getItem() instanceof PotionItem;
         if (flag && mc.options.keyAttack.isDown() && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
         }
      }
   }

   public static boolean onSetScreenHead(Screen screen) {
      Screen currentScreen = Minecraft.getInstance().gui.screen();
      if (screen == null
         && !(currentScreen instanceof CreateWorldScreen)
         && !(currentScreen instanceof JoinMultiplayerScreen)
         && !(currentScreen instanceof SafetyScreen)
         && !(currentScreen instanceof RealmsMainScreen)
         && !(currentScreen instanceof OptionsScreen)
         && !(currentScreen instanceof RealmsGenericErrorScreen)) {
         StateStore.mcScreenCloseFlag.set(true);
      }
      if (!ready()) return false;
      return ((ScreenEvent) Southside.INSTANCE.getEventBus().postCancellable(new ScreenEvent(screen))).isCancelled();
   }

   public static void onSetScreenReturn() {
      if (ready()) {
         ImeOverlayManager.INSTANCE.performActionAlt();
      }
   }

   public static Screen rewriteScreen(Screen screen) {
      // Without a level vanilla replaces a null screen with the title screen itself
      if (screen instanceof TitleScreen || screen == null && Minecraft.getInstance().level == null) {
         DllBootstrap.ensureClientInitialized();
         return new ModdedMainMenu();
      }
      return screen;
   }

   public static void onSetWorldHead(ClientLevel level) {
      if (!ready()) return;
      Southside.INSTANCE.getEventBus().dispatch(new ClientWorldEvent(level));
      MovementUtils.active = false;
      PingSpoofManager.linkedBlockingQueue.clear();
      ServerPacketManager.clear();
   }

   public static void onDisconnectHead() {
      if (ready()) {
         Southside.INSTANCE.getEventBus().dispatch(new DisconnectEvent());
      }
   }

   public static String getWindowTitle() {
      return "杀不死我的 只会让我更强大";
   }

   public static void onRemoveEntityHead(ClientLevel world, int id, Entity.RemovalReason reason) {
      if (!ready()) return;
      Entity entity = world.getEntity(id);
      Southside.INSTANCE.getEventBus().dispatch(new EntityRemoveEvent(entity, reason, world));
   }

   public static void onAddEntityReturn(ClientLevel world, Entity entity) {
      if (!ready()) return;
      Southside.INSTANCE.getEventBus().dispatch(new EntityAddEvent(entity, world));
   }

   public static void applyTimerSpeed(DeltaTracker.Timer timer) {
      float deltaTicks = McAccess.getFloat(DeltaTracker.Timer.class, timer, "deltaTicks");
      McAccess.setFloat(DeltaTracker.Timer.class, timer, "deltaTicks", deltaTicks * TimerSpeedManager.getTimerSpeed());
   }

   public static boolean onCharTypedHead(KeyboardHandler handler, long window, CharacterEvent event) {
      Minecraft mc = McAccess.getObject(KeyboardHandler.class, handler, "minecraft");
      return mc != null && window == mc.getWindow().handle() && ImeOverlayManager.INSTANCE.isKeyDown(event.codepoint());
   }

   public static void onKeyPressHead(KeyboardHandler handler, long window, int action, KeyEvent event) {
      if (!ready()) return;
      Minecraft mc = McAccess.getObject(KeyboardHandler.class, handler, "minecraft");
      if (mc != null && window == mc.getWindow().handle() && mc.gui.screen() == null) {
         int key = event.key();
         Southside.INSTANCE.getEventBus().dispatch(new KeyCodeEvent(key, event.keycode(), action, event.modifiers()));
         if (action == 1 && key != -1) {
            Southside.INSTANCE.getEventBus().dispatch(new KeyPressEvent(key));
         }
      }
   }

   public static void onMouseButtonTail(MouseHandler handler, long window, MouseButtonInfo info, int action) {
      if (!ready()) return;
      Minecraft mc = McAccess.getObject(MouseHandler.class, handler, "minecraft");
      if (mc != null && window == mc.getWindow().handle()) {
         // Consumers use the client's own numbering (0 left, 1 right, 2 middle), not SDL's
         Southside.INSTANCE.getEventBus().postEvent(new ButtonEvent(MouseState.fromSdl(info.button()), action, info.modifiers()));
      }
   }

   private static float calcImpulse(boolean pos, boolean neg) {
      if (pos == neg) return 0.0F;
      return pos ? 1.0F : -1.0F;
   }

   private static void updateMoveVec(KeyboardInput ki) {
      float fwd = calcImpulse(ki.keyPresses.forward(), ki.keyPresses.backward());
      float left = calcImpulse(ki.keyPresses.left(), ki.keyPresses.right());
      McAccess.setObject(ClientInput.class, ki, "moveVector", new Vec2(left, fwd).normalized());
   }

   public static void onKeyboardInputTickTail(KeyboardInput ki) {
      if (!ready()) return;
      Options options = McAccess.getObject(KeyboardInput.class, ki, "options");
      ki.keyPresses = new Input(
         options.keyUp.isDown(),
         options.keyDown.isDown(),
         options.keyLeft.isDown(),
         options.keyRight.isDown(),
         options.keyJump.isDown(),
         options.keyShift.isDown(),
         options.keySprint.isDown()
      );
      updateMoveVec(ki);
      ForwardEvent forwardEvent = (ForwardEvent) Southside.INSTANCE.getEventBus().postCancellableEvent(
         new ForwardEvent(
            ki.keyPresses.forward(),
            ki.keyPresses.backward(),
            ki.keyPresses.left(),
            ki.keyPresses.right(),
            ki.keyPresses.shift(),
            ki.keyPresses.jump(),
            ki.keyPresses.sprint(),
            false
         )
      );
      ki.keyPresses = new Input(
         forwardEvent.isForward(),
         forwardEvent.isBackward(),
         forwardEvent.isLeft(),
         forwardEvent.isRight(),
         forwardEvent.isJump(),
         forwardEvent.isSneak(),
         forwardEvent.isSprint()
      );
      updateMoveVec(ki);
      if (!forwardEvent.isModified()
         && Minecraft.getInstance().player != null
         && !RotationManager.isValidEx()
         && RotationManager.isValid()
         && RotationManager.getCurrentRotation() != null) {
         Rotation activeRotation = RotationManager.getActiveRotation();
         float rawForward = calcImpulse(ki.keyPresses.forward(), ki.keyPresses.backward());
         float rawLeft = calcImpulse(ki.keyPresses.left(), ki.keyPresses.right());
         float f = Math.max(Math.abs(rawForward), Math.abs(rawLeft));
         double d = MovementUtils.evaluate(MovementUtils.computeFloat(rawForward, rawLeft) - activeRotation.yaw);
         double d2 = Math.abs(d);
         float f2 = 0.0F;
         float f3 = 0.0F;
         if (d2 <= 67.5) {
            f2++;
         } else if (d2 >= 112.5) {
            f2--;
         }
         if (d >= 22.5 && d <= 157.5) {
            f3--;
         } else if (d <= -22.5 && d >= -157.5) {
            f3++;
         }
         f2 *= f;
         f3 *= f;
         ki.keyPresses = new Input(
            f2 == 1.0F,
            f2 != 1.0F && f2 != 0.0F,
            f3 == 1.0F,
            f3 != 1.0F && f3 != 0.0F,
            forwardEvent.isJump(),
            forwardEvent.isSneak(),
            forwardEvent.isSprint()
         );
      }
      updateMoveVec(ki);
      Southside.INSTANCE.getEventBus().postEvent(new KeyboardInputEvent());
   }

   public static Optional<Resource> onGetResource(Identifier id, Optional<Resource> vanilla) {
      if (vanilla != null && vanilla.isPresent()) {
         return vanilla;
      }
      Optional<Resource> virtual = PayloadResources.getMcResource(id);
      return virtual.isPresent() ? virtual : vanilla;
   }

   public static List<Resource> onGetResourceStack(Identifier id, List<Resource> vanilla) {
      if (vanilla != null && !vanilla.isEmpty()) {
         return vanilla;
      }
      List<Resource> virtual = PayloadResources.getMcResourceStack(id);
      return !virtual.isEmpty() ? virtual : vanilla;
   }

   public static java.util.Set<String> onGetNamespaces(java.util.Set<String> vanilla) {
      if (vanilla != null && vanilla.contains("southside") && vanilla.contains("oneconfig")) {
         return vanilla;
      }
      java.util.Set<String> merged = new java.util.LinkedHashSet<>();
      if (vanilla != null) merged.addAll(vanilla);
      merged.add("southside");
      merged.add("oneconfig");
      return merged;
   }

   public static List<net.minecraft.server.packs.PackResources> onCreateReloadPacks(
      net.minecraft.server.packs.resources.ReloadableResourceManager rm,
      List<net.minecraft.server.packs.PackResources> packs
   ) {
      try {
         Object type = McAccess.getObject(net.minecraft.server.packs.resources.ReloadableResourceManager.class, rm, "type");
         if (type != net.minecraft.server.packs.PackType.CLIENT_RESOURCES) {
            return packs;
         }
         net.minecraft.server.packs.PackResources vp = PayloadResources.getVirtualPack();
         for (net.minecraft.server.packs.PackResources p : packs) {
            if (p == vp || (p != null && "southside_payload".equals(p.packId()))) {
               return packs;
            }
         }
         List<net.minecraft.server.packs.PackResources> out = new java.util.ArrayList<>(packs.size() + 1);
         out.addAll(packs);
         out.add(vp);
         return out;
      } catch (Throwable ignored) {
         return packs;
      }
   }

   public static Map<Identifier, Resource> onListResources(String path, ResourceManager.Selector selector, Map<Identifier, Resource> vanilla) {
      Map<Identifier, Resource> extra = PayloadResources.listMcResources(path, selector::isIncluded);
      if (extra.isEmpty()) return vanilla;
      Map<Identifier, Resource> merged = new java.util.TreeMap<>(vanilla);
      merged.putAll(extra);
      return merged;
   }
}
