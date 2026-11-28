package dev.southside.command.impl;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.southside.Southside;
import dev.southside.command.Command;
import dev.southside.manager.FriendManager;
import dev.southside.utils.IText;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class FriendCommand extends Command {
   public FriendCommand() {
      super("friend", "管理好友列表", "f");
   }

   @Override
   public void build(LiteralArgumentBuilder<SharedSuggestionProvider> literalArgumentBuilder) {
      literalArgumentBuilder.executes(ctx -> this.listFriends());
      literalArgumentBuilder.then(Command.literal("list").executes(ctx2 -> this.listFriends()));
      literalArgumentBuilder.then(
         Command.literal("add")
            .then(
               Command.getRequiredArgumentBuilder("name", StringArgumentType.word())
                  .suggests(this::getCompletableFuture)
                  .executes(ctx3 -> this.getStringWidth(StringArgumentType.getString(ctx3, "name")))
            )
      );
      literalArgumentBuilder.then(
         Command.literal("del")
            .then(
               Command.getRequiredArgumentBuilder("name", StringArgumentType.word())
                  .suggests(this::getCompletableFuture2)
                  .executes(ctx4 -> this.getStringWidthEx(StringArgumentType.getString(ctx4, "name")))
            )
      );
   }

   private int listFriends() {
      FriendManager friendManager = Southside.INSTANCE.getFriendManager();
      if (friendManager.friends.isEmpty()) {
         this.applyText("好友列表为空。", (ChatFormatting)null);
      } else {
         this.applyText("好友列表 (" + friendManager.friends.size() + "):", (ChatFormatting)null);
         friendManager.friends.stream().sorted(String.CASE_INSENSITIVE_ORDER).forEach(text -> this.performAction(this.getMutableText(text)));
      }

      if (mc.getConnection() != null) {
         List<String> list = this.getStream(friendManager).toList();
         if (!list.isEmpty()) {
            this.applyText("在线玩家，可点击添加:", (ChatFormatting)null);
            list.forEach(text2 -> this.performAction(this.getMutableText2(text2)));
         }
      }

      return 1;
   }

   private int getStringWidth(String text) {
      FriendManager friendManager = Southside.INSTANCE.getFriendManager();
      if (friendManager.friends.contains(text)) {
         this.applyText(text + " 已经在好友列表中。", ChatFormatting.RED);
      } else {
         friendManager.applyTextEx(text);
         this.applyText("已添加好友: " + text, ChatFormatting.GRAY);
      }

      return 1;
   }

   private int getStringWidthEx(String text) {
      FriendManager friendManager = Southside.INSTANCE.getFriendManager();
      if (!friendManager.friends.contains(text)) {
         this.applyText("好友不存在: " + text, ChatFormatting.RED);
      } else {
         friendManager.applyText(text);
         this.applyText("已删除好友: " + text, ChatFormatting.GRAY);
      }

      return 1;
   }

   private CompletableFuture<Suggestions> getCompletableFuture(CommandContext<SharedSuggestionProvider> ctx, SuggestionsBuilder builder) {
      if (mc.getConnection() == null) {
         return Suggestions.empty();
      }

      FriendManager friendManager = Southside.INSTANCE.getFriendManager();
      return SharedSuggestionProvider.suggest(this.getStream(friendManager), builder);
   }

   private CompletableFuture<Suggestions> getCompletableFuture2(CommandContext<SharedSuggestionProvider> ctx, SuggestionsBuilder builder) {
      FriendManager friendManager = Southside.INSTANCE.getFriendManager();
      return SharedSuggestionProvider.suggest(friendManager.friends.stream().sorted(String.CASE_INSENSITIVE_ORDER), builder);
   }

   private Stream<String> getStream(FriendManager friendManager) {
      return mc.getConnection()
         .getOnlinePlayers()
         .stream()
         .map(PlayerInfo::getProfile)
         .<String>map(GameProfile::getName)
         .filter(text -> text != null && !text.isBlank())
         .filter(text2 -> mc.player == null || !text2.equalsIgnoreCase(mc.player.getName().getString()))
         .filter(text3 -> !friendManager.friends.contains(text3))
         .sorted(String.CASE_INSENSITIVE_ORDER);
   }

   private MutableComponent getMutableText(String text) {
      return Component.empty()
         .append(Component.literal("- ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(text).withStyle(ChatFormatting.GREEN))
         .append(Component.literal(" "))
         .append(this.actionButton("删除", ChatFormatting.RED, ".friend del " + text, "点击删除好友 " + text));
   }

   private MutableComponent getMutableText2(String text) {
      return Component.empty()
         .append(Component.literal("- ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(text).withStyle(ChatFormatting.WHITE))
         .append(Component.literal(" "))
         .append(this.actionButton("添加", ChatFormatting.GREEN, ".friend add " + text, "点击添加好友 " + text));
   }

   private MutableComponent actionButton(String text, ChatFormatting formatting, String text2, String text3) {
      return Component.literal("[" + text + "]")
         .setStyle(
            Style.EMPTY
               .withColor(formatting)
               .withClickEvent(new ClickEvent(Action.RUN_COMMAND, text2))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(text3)))
         );
   }

   private void applyText(String text, ChatFormatting formatting) {
      if (Minecraft.getInstance().gui != null) {
         ChatComponent chatHud = Minecraft.getInstance().gui.getChat();
         MutableComponent text2 = Component.empty().append(IText.TEXT);
         MutableComponent text3 = Component.literal(text);
         if (formatting != null) {
            text3.setStyle(Style.EMPTY.withColor(formatting));
         }

         chatHud.addMessage(text2.append(text3));
      }
   }

   private void performAction(Component text) {
      if (text != null && Minecraft.getInstance().gui != null) {
         Minecraft.getInstance().gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(text));
      }
   }
}
