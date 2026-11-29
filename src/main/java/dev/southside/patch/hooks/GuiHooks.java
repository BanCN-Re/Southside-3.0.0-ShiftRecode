package dev.southside.patch.hooks;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.southside.Southside;
import dev.southside.auth.IrcUser;
import dev.southside.command.CommandManager;
import dev.southside.manager.FriendManager;
import dev.southside.manager.IRCManager;
import dev.southside.module.impl.misc.AntiBot;
import dev.southside.module.impl.misc.Teams;
import dev.southside.module.impl.player.Stealer;
import dev.southside.module.impl.render.Chatting;
import dev.southside.module.impl.render.HUD;
import dev.southside.module.impl.render.NameProtect;
import dev.southside.module.impl.render.NoRender;
import dev.southside.module.impl.render.ScoreBoard;
import dev.southside.patch.McAccess;
import dev.southside.patch.StateStore;
import dev.southside.render.ImeOverlayManager;
import dev.southside.render.ProjectionUtils;
import dev.southside.utils.ChatAnimationRenderer;
import dev.southside.utils.ChestTracker;
import dev.southside.utils.IGameRendererExt;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.IText;
import dev.southside.utils.NanoVGHelper;
import dev.southside.utils.OneConfigFonts;
import dev.southside.utils.SmoothEasing;
import dev.southside.utils.heypixel.VIPList;
import dev.southside.utils.render.jello.animation.Easing;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerReconfigScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class GuiHooks {
   private static SmoothEasing hotbarSelectionAnimation;

   private GuiHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   // ---- Gui (InGameHud) hooks ----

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

   public static boolean onRenderHotbarHead(Gui gui, GuiGraphics context, DeltaTracker dt) {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      if (hud != null && hud.isEnabled() && hud.hotbar.getValue()) {
         renderCustomHotbar(gui, hud, context, dt);
         return true;
      }
      return false;
   }

   private static void renderCustomHotbar(Gui gui, HUD hud, GuiGraphics context, DeltaTracker dt) {
      if (hotbarSelectionAnimation == null) {
         hotbarSelectionAnimation = new SmoothEasing(Easing.EASE_IN_SINE, 150L);
      }
      Player cameraPlayer = McAccess.invoke0(Gui.class, gui, "getCameraPlayer");
      if (cameraPlayer == null) return;

      IGameRendererExt.flushGui();
      int n = context.guiWidth() / 2;
      int n2 = n - 99;
      int n3 = context.guiHeight() - 25;
      NanoVGHelper.INSTANCE.performAction(true, l -> NanoVGHelper.INSTANCE.drawRoundedRect(l, n2 - 1, n3 - 1, 200.0F, 24.0F, -1943919834, 6.0F));
      int selected = McAccess.getInt(Inventory.class, cameraPlayer.getInventory(), "selected");
      int n4 = n2 + selected * 22;
      hotbarSelectionAnimation.computeDouble(n4);
      NanoVGHelper.INSTANCE.performAction(true, l2 -> {
         float f = hud.hotbarAnimation.getValue() ? (float) hotbarSelectionAnimation.getCurrentValue() : n4;
         NanoVGHelper.INSTANCE.drawRoundedRect(l2, f, n3, 22.0F, 22.0F, -1, 4.0F, 0.6F);
      });

      List<ItemStack> items = McAccess.getObject(Inventory.class, cameraPlayer.getInventory(), "items");
      Class<?>[] renderSlotParams = new Class<?>[]{GuiGraphics.class, int.class, int.class, DeltaTracker.class, Player.class, ItemStack.class, int.class};
      for (int i = 0; i < 9; i++) {
         int n5 = n2 + i * 22 + 3;
         McAccess.invoke(Gui.class, gui, "renderSlot", renderSlotParams, context, n5, n3 + 3, dt, cameraPlayer, items.get(i), i + 1);
      }

      ItemStack offHand = cameraPlayer.getOffhandItem();
      if (!offHand.isEmpty()) {
         HumanoidArm opp = cameraPlayer.getMainArm().getOpposite();
         int n6 = opp == HumanoidArm.LEFT ? n2 - 24 : n + 99 + 4;
         McAccess.invoke(Gui.class, gui, "renderSlot", renderSlotParams, context, n6, n3 + 3, dt, cameraPlayer, offHand, 10);
      }

      Minecraft mc = McAccess.getObject(Gui.class, gui, "minecraft");
      if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
         float prog = cameraPlayer.getAttackStrengthScale(0.0F);
         if (prog < 1.0F) {
            int n7 = n3 + 2;
            int n8 = cameraPlayer.getMainArm() == HumanoidArm.RIGHT ? n2 - 22 : n + 99 + 6;
            int n9 = (int) (prog * 19.0F);
            Identifier bg = McAccess.getStaticObject(Gui.class, "HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE");
            Identifier fg = McAccess.getStaticObject(Gui.class, "HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE");
            context.blitSprite(RenderPipelines.GUI_TEXTURED, bg, n8, n7, 18, 18);
            context.blitSprite(RenderPipelines.GUI_TEXTURED, fg, 18, 18, 0, 18 - n9, n8, n7 + 18 - n9, 18, n9);
         }
      }
   }

   public static void renderPlayerHealth(Gui gui, GuiGraphics context) {
      Player cameraPlayer = McAccess.invoke0(Gui.class, gui, "getCameraPlayer");
      if (cameraPlayer == null) return;

      int tickCount = McAccess.getInt(Gui.class, gui, "tickCount");
      long healthBlinkTime = McAccess.getLong(Gui.class, gui, "healthBlinkTime");
      int lastHealth = McAccess.getInt(Gui.class, gui, "lastHealth");
      long lastHealthTime = McAccess.getLong(Gui.class, gui, "lastHealthTime");
      int displayHealth = McAccess.getInt(Gui.class, gui, "displayHealth");
      RandomSource random = McAccess.getObject(Gui.class, gui, "random");

      int n = Mth.ceil(cameraPlayer.getHealth());
      boolean flag = healthBlinkTime > tickCount && (healthBlinkTime - tickCount) / 3L % 2L == 1L;
      long now = Util.getMillis();
      if (n < lastHealth && cameraPlayer.invulnerableTime > 0) {
         lastHealthTime = now;
         healthBlinkTime = tickCount + 20;
         McAccess.setLong(Gui.class, gui, "lastHealthTime", lastHealthTime);
         McAccess.setLong(Gui.class, gui, "healthBlinkTime", healthBlinkTime);
      } else if (n > lastHealth && cameraPlayer.invulnerableTime > 0) {
         lastHealthTime = now;
         healthBlinkTime = tickCount + 10;
         McAccess.setLong(Gui.class, gui, "lastHealthTime", lastHealthTime);
         McAccess.setLong(Gui.class, gui, "healthBlinkTime", healthBlinkTime);
      }
      if (now - lastHealthTime > 1000L) {
         lastHealth = n;
         displayHealth = n;
         lastHealthTime = now;
         McAccess.setInt(Gui.class, gui, "displayHealth", displayHealth);
         McAccess.setLong(Gui.class, gui, "lastHealthTime", lastHealthTime);
      }
      McAccess.setInt(Gui.class, gui, "lastHealth", n);

      random.setSeed(tickCount * 312871L);
      FoodData hunger = cameraPlayer.getFoodData();
      int foodLevel = hunger.getFoodLevel();
      int n2 = context.guiWidth() / 2 - 91;
      int n3 = context.guiWidth() / 2 + 91;
      int n4 = context.guiHeight() - 39;
      float f = Math.max((float) cameraPlayer.getAttributeValue(Attributes.MAX_HEALTH), Math.max(displayHealth, n));
      int n5 = Mth.ceil(cameraPlayer.getAbsorptionAmount());
      int n6 = Mth.ceil((f + n5) / 2.0F / 10.0F);
      int n7 = Math.max(10 - (n6 - 2), 3);
      int n8 = n4 - (n6 - 1) * n7 - 10;
      boolean customHotbar = ready() && Southside.INSTANCE.getModuleManager().getModule(HUD.class).hotbar.getValue();
      if (customHotbar) n8 -= 4;

      int n9 = n4 - 10;
      int armor = cameraPlayer.getArmorValue();
      int n10 = cameraPlayer.hasEffect(MobEffects.REGENERATION) ? tickCount % Mth.ceil(f + 5.0F) : -1;

      Identifier armorFull = McAccess.getStaticObject(Gui.class, "ARMOR_FULL_SPRITE");
      Identifier armorHalf = McAccess.getStaticObject(Gui.class, "ARMOR_HALF_SPRITE");
      Identifier armorEmpty = McAccess.getStaticObject(Gui.class, "ARMOR_EMPTY_SPRITE");
      Identifier foodEmptyH = McAccess.getStaticObject(Gui.class, "FOOD_EMPTY_HUNGER_SPRITE");
      Identifier foodHalfH = McAccess.getStaticObject(Gui.class, "FOOD_HALF_HUNGER_SPRITE");
      Identifier foodFullH = McAccess.getStaticObject(Gui.class, "FOOD_FULL_HUNGER_SPRITE");
      Identifier foodEmpty = McAccess.getStaticObject(Gui.class, "FOOD_EMPTY_SPRITE");
      Identifier foodHalf = McAccess.getStaticObject(Gui.class, "FOOD_HALF_SPRITE");
      Identifier foodFull = McAccess.getStaticObject(Gui.class, "FOOD_FULL_SPRITE");
      Identifier airSprite = McAccess.getStaticObject(Gui.class, "AIR_SPRITE");
      Identifier airPop = McAccess.getStaticObject(Gui.class, "AIR_POPPING_SPRITE");

      Profiler.get().push("armor");
      if (armor > 0) {
         for (int i = 0; i < 10; i++) {
            int n11 = n2 + i * 8;
            int n12 = i * 2 + 1;
            Identifier id = n12 < armor ? armorFull : (n12 == armor ? armorHalf : armorEmpty);
            context.blitSprite(RenderPipelines.GUI_TEXTURED, id, n11, n8, 9, 9);
         }
      }

      Profiler.get().popPush("health");
      if (customHotbar) n4 -= 4;

      McAccess.invoke(Gui.class, gui, "renderHearts",
         new Class<?>[]{GuiGraphics.class, Player.class, int.class, int.class, int.class, int.class, float.class, int.class, int.class, int.class, boolean.class},
         context, cameraPlayer, n2, n4, n7, n10, f, n, displayHealth, n5, flag);

      LivingEntity ridden = McAccess.invoke0(Gui.class, gui, "getPlayerVehicleWithHealth");
      int heartCount = McAccess.invoke(Gui.class, gui, "getVehicleMaxHearts", new Class<?>[]{LivingEntity.class}, ridden);
      if (heartCount == 0) {
         Profiler.get().popPush("food");
         for (int j = 0; j < 10; j++) {
            int n13 = n4;
            boolean hasHunger = cameraPlayer.hasEffect(MobEffects.HUNGER);
            Identifier id2 = hasHunger ? foodEmptyH : foodEmpty;
            Identifier id3 = hasHunger ? foodHalfH : foodHalf;
            Identifier id4 = hasHunger ? foodFullH : foodFull;
            if (hunger.getSaturationLevel() <= 0.0F && tickCount % (foodLevel * 3 + 1) == 0) {
               n13 = n4 + (random.nextInt(3) - 1);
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
         int rows = McAccess.invoke(Gui.class, gui, "getVisibleVehicleHeartRows", new Class<?>[]{int.class}, heartCount);
         n9 -= (rows - 1) * 10;
         if (customHotbar) n9 -= 4;
         int n16 = Mth.ceil((n15 - 2) * 10.0 / maxAir);
         int n17 = Mth.ceil(n15 * 10.0 / maxAir) - n16;
         for (int k = 0; k < n16 + n17; k++) {
            Identifier id5 = k < n16 ? airSprite : airPop;
            context.blitSprite(RenderPipelines.GUI_TEXTURED, id5, n3 - k * 8 - 9, n9, 9, 9);
         }
      }
      Profiler.get().pop();
   }

   public static boolean onRenderContextualInfoBarBg(Gui gui, GuiGraphics context) {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      Minecraft mc = McAccess.getObject(Gui.class, gui, "minecraft");
      if (hud != null && hud.isEnabled() && hud.hotbar.getValue()
         && mc.gameMode != null && mc.gameMode.hasExperience()
         && mc.player != null && mc.player.getXpNeededForNextLevel() > 0) {
         int n = context.guiWidth() / 2 - 91;
         int n2 = (int) (mc.player.experienceProgress * 183.0F);
         int n3 = context.guiHeight() - 32;
         int lvl = mc.player.experienceLevel;
         IGameRendererExt.flushGui();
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
         return true;
      }
      return false;
   }

   public static boolean shouldCancelContextualBar(Gui gui) {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      Minecraft mc = McAccess.getObject(Gui.class, gui, "minecraft");
      return hud != null && hud.isEnabled() && hud.hotbar.getValue()
         && mc.gameMode != null && mc.gameMode.hasExperience()
         && mc.player != null && mc.player.getXpNeededForNextLevel() > 0;
   }

   public static boolean shouldCancelExperienceLevel(Gui gui) {
      if (!ready()) return false;
      HUD hud = Southside.INSTANCE.getModuleManager().getModule(HUD.class);
      Minecraft mc = McAccess.getObject(Gui.class, gui, "minecraft");
      return hud != null && hud.isEnabled() && hud.hotbar.getValue()
         && mc.gameMode != null && mc.gameMode.hasExperience();
   }

   // ---- ChatComponent ----

   public static boolean onChatRenderHead(GuiGraphics context, int n, int n2, int n3) {
      if (ready() && IMinecraft.mc.level != null) {
         Chatting chatting = Southside.INSTANCE.getModuleManager().getModule(Chatting.class);
         if (chatting != null && chatting.isEnabled()) {
            ChatAnimationRenderer.render(context, n, n2, n3);
            return true;
         }
      }
      return false;
   }

   // ---- PlayerTabOverlay ----

   public static Component redirectPlayerTabName(PlayerTabOverlay hud, PlayerInfo entry) {
      Component playerName = hud.getNameForDisplay(entry);
      Southside ss = Southside.INSTANCE;
      Minecraft mc = Minecraft.getInstance();
      if (ss != null && mc != null) {
         FriendManager fm = ss.getFriendManager();
         UUID uuid = entry.getProfile() != null ? entry.getProfile().id() : null;
         String name = entry.getProfile() != null ? entry.getProfile().name() : null;
         Player player = mc.level != null && uuid != null ? mc.level.getPlayerByUUID(uuid) : null;
         IrcUser ircUser = uuid != null ? IRCManager.getIrcUser(uuid.toString()) : null;
         boolean isBot = player != null && AntiBot.isBot(player);
         boolean isFriend = fm != null && name != null && fm.friends.contains(name);
         boolean isTeam = player != null && Teams.isValidTarget(player);
         if (ircUser == null && !isBot && !isFriend && !isTeam) {
            return playerName;
         }
         MutableComponent prefix = Component.empty();
         if (ircUser != null) {
            prefix.append(Component.literal("[").withStyle(ChatFormatting.GRAY))
               .append(Component.literal(ircUser.getUsername()).withStyle(ChatFormatting.AQUA))
               .append(Component.literal("] ").withStyle(ChatFormatting.GRAY));
            if (NameProtect.isValidEx() && name != null) {
               IRCManager.stringMap.put(ircUser, name);
            }
         }
         if (isBot) prefix.append(Component.literal("[Bot] ").withStyle(ChatFormatting.RED));
         if (isFriend) prefix.append(Component.literal("[Friend] ").withStyle(ChatFormatting.GREEN));
         if (isTeam) prefix.append(Component.literal("[Team] ").withStyle(ChatFormatting.GREEN));
         return prefix.append(playerName.copy());
      }
      return playerName;
   }

   // ---- Screen hooks ----

   public static void onScreenRenderTail(GuiGraphics context) {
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
               Minecraft.getInstance().gui.getChat().addMessage(
                  Component.empty().append(IText.TEXT).append(Component.literal(msg).setStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
               );
            }
         }
         return true;
      }
      return false;
   }

   // ---- ServerReconfigScreen ----

   public static void enableReconfigDisconnect(ServerReconfigScreen screen) {
      Button btn = McAccess.getObject(ServerReconfigScreen.class, screen, "disconnectButton");
      if (btn != null && !btn.active) {
         btn.active = true;
      }
   }

   // ---- ContainerScreen (Silent Stealer Overlay) ----

   public static boolean onContainerRenderHead(ContainerScreen screen, GuiGraphics context) {
      if (!ready()) return false;
      Stealer stealer = Southside.INSTANCE.getModuleManager().getModule(Stealer.class);
      if (stealer != null && stealer.isEnabled() && stealer.silentlyStealing.getValue()) {
         renderContainerOverlay(screen, context);
         return true;
      }
      return false;
   }

   private static void renderContainerOverlay(ContainerScreen screen, GuiGraphics context) {
      ChestMenu menu = McAccess.getObject(AbstractContainerScreen.class, screen, "menu");
      Font font = McAccess.getObject(Screen.class, screen, "font");
      if (menu == null || font == null || Southside.INSTANCE == null) return;
      ChestTracker tracker = Southside.INSTANCE.getChestTracker();
      BlockPos pos = tracker != null ? tracker.findBlockPos() : null;
      if (pos == null) return;
      Vec3 vec = pos.getCenter();
      Vec2 vec2f = ProjectionUtils.getVec2f(vec.x, vec.y, vec.z, 0.0, 0.0);
      if (vec2f == null) return;
      int x = (int) vec2f.x;
      int y = (int) vec2f.y;
      int n = (menu.slots.size() / 9 + 1) * 18 + 10;
      context.fill(x, y, x + 172, y + n, Integer.MIN_VALUE);
      context.drawString(font, "Container Contents", x + 5, y + 5, 16777215);
      int n2 = y + 20 + menu.getRowCount() * 18;
      context.fill(x + 5, n2, x + 5 + 162, n2 + 1, -1);
      for (int i = 0; i < menu.slots.size(); i++) {
         Slot slot = menu.slots.get(i);
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty()) {
            int n5 = x + 5 + (i % 9) * 18;
            int n6 = y + 20 + (i / 9) * 18;
            context.renderItem(stack, n5, n6);
            context.renderItemDecorations(font, stack, n5, n6);
         }
      }
   }

   // ---- CommandSuggestions ('.' command autocomplete) ----

   public static boolean onCommandSuggestionsBeforeCanRead(CommandSuggestions cs, StringReader reader) {
      if (!ready() || CommandManager.getINSTANCE() == null) return false;
      String prefix = ".";
      int len = prefix.length();
      if (reader.canRead(len) && reader.getString().startsWith(prefix, reader.getCursor())) {
         reader.setCursor(reader.getCursor() + len);
         ParseResults<SharedSuggestionProvider> curParse = McAccess.getObject(CommandSuggestions.class, cs, "currentParse");
         if (curParse == null) {
            curParse = CommandManager.getINSTANCE().commandDispatcher.parse(reader, CommandManager.getINSTANCE().commandSource);
            McAccess.setObject(CommandSuggestions.class, cs, "currentParse", curParse);
         }
         EditBox input = McAccess.getObject(CommandSuggestions.class, cs, "input");
         Object suggestions = McAccess.getObject(CommandSuggestions.class, cs, "suggestions");
         boolean keep = McAccess.getBoolean(CommandSuggestions.class, cs, "keepSuggestions");
         int cursor = input.getCursorPosition();
         if (cursor >= 1 && (suggestions == null || !keep)) {
            CompletableFuture<Suggestions> pending = CommandManager.getINSTANCE().commandDispatcher.getCompletionSuggestions(curParse, cursor);
            McAccess.setObject(CommandSuggestions.class, cs, "pendingSuggestions", pending);
            pending.thenRun(() -> {
               CompletableFuture<Suggestions> cur = McAccess.getObject(CommandSuggestions.class, cs, "pendingSuggestions");
               if (cur != null && cur.isDone()) {
                  McAccess.invoke0(CommandSuggestions.class, cs, "updateUsageInfo");
               }
            });
         }
         return true;
      }
      return false;
   }

   // ---- GuiMessage$Line ----

   public static FormattedCharSequence wrapChatLineContent(FormattedCharSequence content) {
      return new VIPList.Class5481Impl(content);
   }

   // ---- IME hooks: EditBox, MultiLineEditBox, AbstractSignEditScreen ----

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

   public static void onEditBoxRenderTail(EditBox box, GuiGraphics context) {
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

   public static void onMultiLineEditBoxRenderTail(MultiLineEditBox box, GuiGraphics context) {
      if (box.isFocused() && box.active && box.visible) {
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

   public static void onSignEditRenderTail(AbstractSignEditScreen screen, GuiGraphics context) {
      TextFieldHelper signField = McAccess.getObject(AbstractSignEditScreen.class, screen, "signField");
      if (signField != null) {
         SignBlockEntity sign = McAccess.getObject(AbstractSignEditScreen.class, screen, "sign");
         String[] messages = McAccess.getObject(AbstractSignEditScreen.class, screen, "messages");
         int line = McAccess.getInt(AbstractSignEditScreen.class, screen, "line");
         Font font = McAccess.getObject(Screen.class, screen, "font");
         String text = messages[line];
         int n = Math.max(0, Math.min(text.length(), signField.getCursorPos()));
         int n2 = font.width(text.substring(0, n)) - font.width(text) / 2;
         int n3 = (line - 2) * sign.getTextLineHeight();
         ImeOverlayManager.INSTANCE.performAction(StateStore.imeTarget(screen), context, n2, n3, n2 + 1, n3 + sign.getTextLineHeight());
      }
   }
}
