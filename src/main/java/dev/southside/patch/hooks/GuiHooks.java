package dev.southside.patch.hooks;

import dev.southside.utils.ClientChat;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.southside.Southside;
import dev.southside.command.CommandManager;
import dev.southside.event.events.DrawContextEvent;
import dev.southside.manager.FriendManager;
import dev.southside.module.impl.misc.AntiBot;
import dev.southside.module.impl.misc.Teams;
import dev.southside.module.impl.player.Stealer;
import dev.southside.module.impl.render.Chatting;
import dev.southside.module.impl.render.HUD;
import dev.southside.module.impl.render.NoRender;
import dev.southside.module.impl.render.ScoreBoard;
import dev.southside.patch.McAccess;
import dev.southside.patch.StateStore;
import dev.southside.render.GuiLayers;
import dev.southside.render.ImeOverlayManager;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.ChatAnimationRenderer;
import dev.southside.utils.ChestTracker;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.IText;
import dev.southside.utils.NanoVGHelper;
import dev.southside.utils.OneConfigFonts;
import dev.southside.utils.SmoothEasing;
import dev.southside.utils.heypixel.VIPList;
import dev.southside.utils.render.jello.animation.Easing;
import java.util.List;
import java.lang.reflect.Constructor;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class GuiHooks {
   private static SmoothEasing hotbarSelectionAnimation;

   private GuiHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   public static boolean shouldCancelEffects() {
      if (!ready()) return false;
      NoRender nr = Southside.INSTANCE.getModuleManager().getModule(NoRender.class);
      return nr != null && nr.isEnabled() && nr.vanillaEffects.getValue();
   }

   public static boolean shouldCancelScoreboardSidebar() {
      if (!ready() || IMinecraft.mc.level == null) return false;
      ScoreBoard sb = Southside.INSTANCE.getModuleManager().getModule(ScoreBoard.class);
      return sb != null && sb.isEnabled();
   }

   public static boolean onRenderHotbarHead(Hud gui, GuiGraphicsExtractor context) {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud != null && hud.isEnabled() && hud.hotbar.getValue()) {
         renderCustomHotbar(gui, hud, context);
         return true;
      }
      return false;
   }

   private static void renderCustomHotbar(Hud gui, HUD hud, GuiGraphicsExtractor context) {
      if (hotbarSelectionAnimation == null) {
         hotbarSelectionAnimation = new SmoothEasing(Easing.EASE_IN_SINE, 150L);
      }
      Player cameraPlayer = McAccess.invoke0(Hud.class, gui, "getCameraPlayer");
      if (cameraPlayer == null) return;

      int n = context.guiWidth() / 2;
      int n2 = n - 99;
      int n3 = context.guiHeight() - 25;
      NanoVGHelper.INSTANCE.performAction(true, l -> NanoVGHelper.INSTANCE.drawRoundedRect(l, n2 - 1, n3 - 1, 200.0F, 24.0F, -1943919834, 6.0F));
      int selected = cameraPlayer.getInventory().getSelectedSlot();
      int n4 = n2 + selected * 22;
      hotbarSelectionAnimation.computeDouble(n4);
      NanoVGHelper.INSTANCE.performAction(true, l2 -> {
         float f = hud.hotbarAnimation.getValue() ? (float) hotbarSelectionAnimation.getCurrentValue() : n4;
         NanoVGHelper.INSTANCE.drawRoundedRect(l2, f, n3, 22.0F, 22.0F, -1, 4.0F, 0.6F);
      });

      List<ItemStack> items = cameraPlayer.getInventory().getNonEquipmentItems();
      Class<?>[] slotParams = new Class<?>[]{GuiGraphicsExtractor.class, int.class, int.class, Player.class, ItemStack.class, int.class};
      for (int i = 0; i < 9; i++) {
         int n5 = n2 + i * 22 + 3;
         McAccess.invoke(Hud.class, gui, "extractSlot", slotParams, context, n5, n3 + 3, cameraPlayer, items.get(i), i + 1);
      }

      ItemStack offHand = cameraPlayer.getOffhandItem();
      if (!offHand.isEmpty()) {
         HumanoidArm opp = cameraPlayer.getMainArm().getOpposite();
         int n6 = opp == HumanoidArm.LEFT ? n2 - 24 : n + 99 + 4;
         McAccess.invoke(Hud.class, gui, "extractSlot", slotParams, context, n6, n3 + 3, cameraPlayer, offHand, 10);
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
         float prog = cameraPlayer.getAttackStrengthScale(0.0F);
         if (prog < 1.0F) {
            int n7 = n3 + 2;
            int n8 = cameraPlayer.getMainArm() == HumanoidArm.RIGHT ? n2 - 22 : n + 99 + 6;
            int n9 = (int) (prog * 19.0F);
            Identifier bg = McAccess.getStaticObject(Hud.class, "HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE");
            Identifier fg = McAccess.getStaticObject(Hud.class, "HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE");
            context.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, bg, n8, n7, 18, 18);
            context.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, fg, 18, 18, 0, 18 - n9, n8, n7 + 18 - n9, 18, n9);
         }
      }
   }

   /** Health, armor, food and air move up to clear the taller custom hotbar. */
   public static void raiseStatusBars(GuiGraphicsExtractor context) {
      context.pose().pushMatrix();
      if (ready() && Southside.INSTANCE.getModuleManager().getModule(HUD.class).hotbar.getValue()) {
         context.pose().translate(0.0F, -4.0F);
      }
   }

   public static void restoreStatusBars(GuiGraphicsExtractor context) {
      context.pose().popMatrix();
   }

   public static void contextualBarBackground(ContextualBar bar, GuiGraphicsExtractor context) {
      if (!replacesContextualBar()) {
         bar.extractBackground(context);
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      int n = context.guiWidth() / 2 - 91;
      int n2 = (int) (mc.player.experienceProgress * 183.0F);
      int n3 = context.guiHeight() - 32;
      int lvl = mc.player.experienceLevel;
      NanoVGHelper.INSTANCE.performAction(true, l -> {
         NanoVGHelper.INSTANCE.drawRoundedRect(l, n, n3, 182.0F, 4.0F, -13421773, 1.0F);
         if (n2 > 0) {
            NanoVGHelper.INSTANCE.drawRoundedRect(l, n, n3, n2, 3.0F, -11154347, 1.0F);
         }
         if (lvl > 0) {
            Profiler.get().push("expLevel");
            String text = String.valueOf(lvl);
            float tw = NanoVGHelper.INSTANCE.getTextWidth(l, text, 9.0F, OneConfigFonts.BOLD);
            float fx = n + (182.0F - tw) / 2.0F;
            float fy = n3 - 5;
            NanoVGHelper.INSTANCE.drawTextEx(l, text, fx - 1.0F, fy, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, fx + 1.0F, fy, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, fx, fy - 1.0F, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, fx, fy + 1.0F, -16777216, 9.0F, OneConfigFonts.BOLD);
            NanoVGHelper.INSTANCE.drawTextEx(l, text, fx, fy, -11154347, 9.0F, OneConfigFonts.BOLD);
            Profiler.get().pop();
         }
      });
   }

   public static void contextualBarState(ContextualBar bar, GuiGraphicsExtractor context) {
      if (!replacesContextualBar()) {
         bar.extractRenderState(context);
      }
   }

   public static void experienceLevel(GuiGraphicsExtractor context, Font font, int level) {
      // The custom experience bar draws the level itself.
      if (!customHotbarWithExperience()) {
         ContextualBar.extractExperienceLevel(context, font, level);
      }
   }

   private static boolean customHotbarWithExperience() {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      Minecraft mc = Minecraft.getInstance();
      return hud != null && hud.isEnabled() && hud.hotbar.getValue()
         && mc.gameMode != null && mc.gameMode.hasExperience();
   }

   private static boolean replacesContextualBar() {
      Minecraft mc = Minecraft.getInstance();
      return customHotbarWithExperience() && mc.player != null && mc.player.getXpNeededForNextLevel() > 0;
   }

   private static boolean hudDrawn;

   public static void onGuiExtractionHead() {
      hudDrawn = false;
      GuiLayers.beginExtraction(Minecraft.getInstance().level != null);
   }

   public static void beforeScreenExtraction(GuiGraphicsExtractor context) {
      drawClientHud(context);
      GuiLayers.beginScreen();
   }

   public static void afterGuiExtraction(GuiGraphicsExtractor context) {
      drawClientHud(context);
      GuiLayers.endExtraction();
   }

   private static void drawClientHud(GuiGraphicsExtractor context) {
      Minecraft mc = Minecraft.getInstance();
      if (!hudDrawn && ready() && mc.isGameLoadFinished()) {
         hudDrawn = true;
         Southside.INSTANCE.getEventBus().dispatch(new DrawContextEvent(context, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
      }
   }

   public static boolean onChatRenderHead(GuiGraphicsExtractor context, int tick) {
      if (ready() && IMinecraft.mc.level != null) {
         Chatting chatting = Southside.INSTANCE.getModuleManager().getModule(Chatting.class);
         if (chatting != null && chatting.isEnabled()) {
            Minecraft mc = Minecraft.getInstance();
            ChatAnimationRenderer.render(context, tick, (int) mc.mouseHandler.getScaledXPos(mc.getWindow()),
               (int) mc.mouseHandler.getScaledYPos(mc.getWindow()));
            return true;
         }
      }
      return false;
   }

   public static Component redirectPlayerTabName(PlayerTabOverlay hud, PlayerInfo entry) {
      Component playerName = hud.getNameForDisplay(entry);
      Southside ss = Southside.INSTANCE;
      Minecraft mc = Minecraft.getInstance();
      if (ss != null && mc != null) {
         FriendManager fm = ss.getFriendManager();
         UUID uuid = entry.getProfile() != null ? entry.getProfile().id() : null;
         String name = entry.getProfile() != null ? entry.getProfile().name() : null;
         Player player = mc.level != null && uuid != null ? mc.level.getPlayerByUUID(uuid) : null;
         boolean isBot = player != null && AntiBot.isBot(player);
         boolean isFriend = fm != null && name != null && fm.friends.contains(name);
         boolean isTeam = player != null && Teams.isValidTarget(player);
         if (!isBot && !isFriend && !isTeam) {
            return playerName;
         }
         MutableComponent prefix = Component.empty();
         if (isBot) prefix.append(Component.literal("[Bot] ").withStyle(ChatFormatting.RED));
         if (isFriend) prefix.append(Component.literal("[Friend] ").withStyle(ChatFormatting.GREEN));
         if (isTeam) prefix.append(Component.literal("[Team] ").withStyle(ChatFormatting.GREEN));
         return prefix.append(playerName.copy());
      }
      return playerName;
   }

   public static void onScreenRenderTail(GuiGraphicsExtractor context) {
      if (ready()) {
         ImeOverlayManager.INSTANCE.render(context);
      }
   }

   public static boolean onHandleTextClickHead(ClickEvent clickEvent) {
      if (!ready()) return false;
      if (clickEvent instanceof ClickEvent.RunCommand rc && rc.command().startsWith(".")) {
         try {
            Southside.INSTANCE.getCommandManager().applyText(rc.command().substring(1));
         } catch (CommandSyntaxException e) {
            String msg = e.getMessage();
            if (msg != null && Minecraft.getInstance().gui != null) {
               ClientChat.print(
                  Component.empty().append(IText.TEXT).append(Component.literal(msg).setStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
               );
            }
         }
         return true;
      }
      return false;
   }

   public static void enableReconfigDisconnect(ServerReconfigScreen screen) {
      Button btn = McAccess.getObject(ServerReconfigScreen.class, screen, "disconnectButton");
      if (btn != null && !btn.active) {
         btn.active = true;
      }
   }

   public static boolean isSilentStealing() {
      if (!ready()) return false;
      Stealer stealer = Southside.INSTANCE.getModuleManager().getModule(Stealer.class);
      return stealer != null && stealer.isEnabled() && stealer.silentlyStealing.getValue();
   }

   public static boolean onContainerRenderHead(AbstractContainerScreen<?> screen, GuiGraphicsExtractor context) {
      if (screen instanceof ContainerScreen container && isSilentStealing()) {
         renderContainerOverlay(container, context);
         return true;
      }
      return false;
   }

   private static void renderContainerOverlay(ContainerScreen screen, GuiGraphicsExtractor context) {
      ChestMenu menu = McAccess.getObject(AbstractContainerScreen.class, screen, "menu");
      Font font = McAccess.getObject(Screen.class, screen, "font");
      if (menu == null || font == null || Southside.INSTANCE == null) return;
      ChestTracker tracker = Southside.INSTANCE.getChestTracker();
      BlockPos pos = tracker != null ? tracker.findBlockPos() : null;
      if (pos == null) return;
      Vec3 vec = Vec3.atCenterOf(pos);
      Vec2 vec2f = ProjectionUtils.getVec2f(vec.x, vec.y, vec.z, 0.0, 0.0);
      if (vec2f == null) return;
      int x = (int) vec2f.x;
      int y = (int) vec2f.y;
      int n = (menu.slots.size() / 9 + 1) * 18 + 10;
      context.fill(x, y, x + 172, y + n, Integer.MIN_VALUE);
      context.text(font, "Container Contents", x + 5, y + 5, 16777215);
      int n2 = y + 20 + menu.getRowCount() * 18;
      context.fill(x + 5, n2, x + 5 + 162, n2 + 1, -1);
      for (int i = 0; i < menu.slots.size(); i++) {
         Slot slot = menu.slots.get(i);
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty()) {
            int n5 = x + 5 + (i % 9) * 18;
            int n6 = y + 20 + (i / 9) * 18;
            context.item(stack, n5, n6);
            context.itemDecorations(font, stack, n5, n6);
         }
      }
   }

   public static boolean onCommandSuggestionsBeforeCanRead(CommandSuggestions cs, StringReader reader) {
      if (!ready() || CommandManager.getINSTANCE() == null) return false;
      String prefix = ".";
      int len = prefix.length();
      if (reader.canRead(len) && reader.getString().startsWith(prefix, reader.getCursor())) {
         reader.setCursor(reader.getCursor() + len);
         SuggestionBox.Result curParse = McAccess.getObject(CommandSuggestions.class, cs, "currentParse");
         if (curParse == null) {
            curParse = newSuggestionBox(CommandManager.getINSTANCE().commandDispatcher)
               .parse(reader, CommandManager.getINSTANCE().commandSource());
            McAccess.setObject(CommandSuggestions.class, cs, "currentParse", curParse);
         }
         EditBox input = McAccess.getObject(CommandSuggestions.class, cs, "input");
         Object suggestions = McAccess.getObject(CommandSuggestions.class, cs, "suggestions");
         boolean keep = McAccess.getBoolean(CommandSuggestions.class, cs, "keepSuggestions");
         int cursor = input.getCursorPosition();
         if (cursor >= 1 && (suggestions == null || !keep)) {
            CompletableFuture<Suggestions> pending = curParse.computeSuggestions(cursor);
            McAccess.setObject(CommandSuggestions.class, cs, "pendingSuggestions", pending);
            ParseResults<SuggestionContext> parsed = curParse.parseResults();
            pending.thenAccept(result -> {
               CompletableFuture<Suggestions> cur = McAccess.getObject(CommandSuggestions.class, cs, "pendingSuggestions");
               if (cur != null && cur.isDone()) {
                  McAccess.invoke(CommandSuggestions.class, cs, "updateUsageInfo",
                     new Class<?>[]{ParseResults.class, Suggestions.class}, parsed, result);
               }
            });
         }
         return true;
      }
      return false;
   }

   /** 26.4 only builds a SuggestionBox from server packets; the client commands need their own. */
   private static SuggestionBox newSuggestionBox(CommandDispatcher<SuggestionContext> dispatcher) {
      try {
         Constructor<SuggestionBox> constructor = SuggestionBox.class.getDeclaredConstructor(CommandDispatcher.class);
         constructor.setAccessible(true);
         return constructor.newInstance(dispatcher);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException("Cannot create a suggestion box", e);
      }
   }

   public static FormattedCharSequence wrapChatLineContent(FormattedCharSequence content) {
      return new VIPList.Class5481Impl(content);
   }

   public static void onEditBoxFocus(EditBox box, boolean focused) {
      boolean editable = McAccess.getBoolean(EditBox.class, box, "isEditable");
      if (focused && editable) {
         ImeOverlayManager.INSTANCE.performAction(StateStore.imeTarget(box));
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(StateStore.imeTarget(box));
      }
   }

   public static void onEditBoxEditable(EditBox box, boolean editable) {
      if (!editable) {
         ImeOverlayManager.INSTANCE.performActionEx(StateStore.imeTarget(box));
      }
   }

   public static void onEditBoxRenderTail(EditBox box, GuiGraphicsExtractor context) {
      boolean editable = McAccess.getBoolean(EditBox.class, box, "isEditable");
      if (box.isFocused() && box.active && box.isVisible() && editable) {
         Font font = McAccess.getObject(EditBox.class, box, "font");
         int displayPos = McAccess.getInt(EditBox.class, box, "displayPos");
         int n3 = Math.max(displayPos, Math.min(box.getValue().length(), box.getCursorPosition()));
         int n4 = box.getX() + (box.isBordered() ? 4 : 0) + Math.min(box.getInnerWidth(), font.width(box.getValue().substring(displayPos, n3)));
         int n5 = box.isBordered() ? box.getY() + (box.getHeight() - 8) / 2 : box.getY();
         ImeOverlayManager.INSTANCE.performAction(StateStore.imeTarget(box), context, n4, n5, n4 + 1, n5 + 10);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(StateStore.imeTarget(box));
      }
   }

   public static void onMultiLineEditBoxFocus(MultiLineEditBox box, boolean focused) {
      if (focused) {
         ImeOverlayManager.INSTANCE.performAction(StateStore.imeTarget(box));
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(StateStore.imeTarget(box));
      }
   }

   public static void onMultiLineEditBoxRenderTail(MultiLineEditBox box, GuiGraphicsExtractor context) {
      if (box.isFocused() && box.active && box.isVisible()) {
         MultilineTextField tf = McAccess.getObject(MultiLineEditBox.class, box, "textField");
         Font font = McAccess.getObject(MultiLineEditBox.class, box, "font");
         int curLine = tf.getLineAtCursor();
         Object lineView = tf.getLineView(curLine);
         int beginIdx = McAccess.getInt(lineView, "beginIndex");
         int innerLeft = McAccess.invoke0(box, "getInnerLeft");
         int innerTop = McAccess.invoke0(box, "getInnerTop");
         int n3 = innerLeft + font.width(tf.value().substring(beginIdx, tf.cursor()));
         int n4 = innerTop + curLine * 9;
         ImeOverlayManager.INSTANCE.performAction(StateStore.imeTarget(box), context, n3, n4, n3 + 1, n4 + 10);
      } else {
         ImeOverlayManager.INSTANCE.performActionEx(StateStore.imeTarget(box));
      }
   }
}
