package dev.southside.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.southside.auth.IrcClient;
import dev.southside.auth.IrcState;
import dev.southside.auth.IrcUser;
import dev.southside.command.Command;
import dev.southside.manager.IRCManager;
import dev.southside.module.impl.client.ClientSettings;
import dev.southside.utils.IText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.HoverEvent.Action;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public class IRCCommand extends Command {
   public IRCCommand() {
      super("irc", "Southside irc (TM)");
   }

   private int computeInt(CommandContext<SharedSuggestionProvider> ctx) {
      String string = StringArgumentType.getString(ctx, "message");
      if ((Boolean)ClientSettings.enableIrcChat.getValue()) {
         return IRCManager.INSTANCE.matches(string) ? 1 : 0;
      }

      this.applyTextSafe("未开启IRC聊天");
      return 0;
   }

   @Override
   public void build(LiteralArgumentBuilder<SharedSuggestionProvider> literalArgumentBuilder) {
      literalArgumentBuilder.then(Command.literal("users").executes(IRCCommand::computeIntEx));
      literalArgumentBuilder.then(Command.literal("chat").then(Command.getRequiredArgumentBuilder("message", StringArgumentType.greedyString()).executes(this::computeInt)));
   }

   private static int computeIntEx(CommandContext<SharedSuggestionProvider> ctx) {
      if (!IrcClient.getINSTANCE().isValid()) {
         IText.performActionEx(Component.literal("IRC 尚未连接，无法获取在线用户。"));
         return 0;
      }

      MutableComponent text = Component.literal(" ").withStyle(ChatFormatting.GRAY).append("[").append(Component.literal("IRC").withStyle(ChatFormatting.GOLD)).append("] ");
      text.append(Component.literal("online(" + IrcState.ircUsersSet.size() + "): ").withStyle(ChatFormatting.GRAY));
      IrcState.ircUsersSet.forEach(ircUser -> performAction(text, ircUser));
      if (Minecraft.getInstance().gui != null) {
         Minecraft.getInstance().gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(text));
      }

      return 1;
   }

   private static void performAction(MutableComponent text, IrcUser ircUser) {
      Style style = Style.EMPTY.withColor(ircUser.getUuids().isEmpty() ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);
      String text2 = ircUser.getUuids().isEmpty() ? "Not in game" : "Hidden";
      if (ircUser.getUuids().contains(mc.player.getUUID().toString())) {
         text2 = ircUser.getUuids().toString();
      }

      text.append(
            Component.literal(ircUser.getUsername())
               .setStyle(
                  Style.EMPTY
                     .withColor(ChatFormatting.GREEN)
                     .withHoverEvent(
                        new HoverEvent(
                           Action.SHOW_TEXT,
                           Component.literal("")
                              .withStyle(ChatFormatting.GRAY)
                              .append("name: ")
                              .append(Component.literal(ircUser.getUsername()).withStyle(ChatFormatting.AQUA))
                              .append("\n")
                              .append("pvp: ")
                              .append(Component.literal(String.valueOf(ircUser.isPvp())).withStyle(ChatFormatting.DARK_PURPLE))
                              .append("\n")
                              .append("uuid: ")
                              .append(Component.literal(text2).setStyle(style))
                        )
                     )
               )
         )
         .append(", ");
   }
}
