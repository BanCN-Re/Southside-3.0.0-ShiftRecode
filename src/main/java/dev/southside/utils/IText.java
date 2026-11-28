package dev.southside.utils;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public interface IText {
   Component TEXT = Component.empty()
      .append(Component.literal("[").setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)))
      .append(Component.literal("S").setStyle(Style.EMPTY.withColor(ChatFormatting.DARK_AQUA)))
      .append(Component.literal("] ").setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)));

   static void performAction(Component text) {
      performAction(text, ChatFormatting.GRAY);
   }

   static void applyText(String text, Object... objArray) {
      if (text != null && Minecraft.getInstance().gui != null) {
         for (Object obj : objArray) {
            text = text.replaceFirst("\\{}", obj != null ? obj.toString() : "null");
         }

         Minecraft.getInstance().gui.getChat().addMessage(Component.empty().append(TEXT).append(Component.literal(text)));
      }
   }

   static void performActionEx(Component text) {
      performAction(text, ChatFormatting.RED);
   }

   private static void performAction(Component text, ChatFormatting formatting) {
      if (text != null && Minecraft.getInstance().gui != null) {
         Minecraft.getInstance().gui.getChat().addMessage(Component.empty().append(TEXT).append(text).setStyle(Style.EMPTY.withColor(formatting)));
      }
   }

   static void applyText(String text, String text2, String text3, String text4) {
      ChatFormatting formatting = switch (text4) {
         case "Admin" -> ChatFormatting.RED;
         case "Reseller" -> ChatFormatting.DARK_BLUE;
         default -> ChatFormatting.WHITE;
      };
      String text5 = String.valueOf(ChatFormatting.AQUA);
      String text6 = String.valueOf(ChatFormatting.RESET);
      String text7 = String.valueOf(ChatFormatting.GREEN);
      String text8 = String.valueOf(ChatFormatting.RESET);
      String text9 = String.valueOf(ChatFormatting.BOLD);
      String text10 = String.valueOf(ChatFormatting.GOLD);
      String text11 = String.valueOf(ChatFormatting.RESET);
      String text12 = String.valueOf(formatting);
      String text13 = String.valueOf(ChatFormatting.RESET);
      String text14 = String.valueOf(ChatFormatting.RESET);
      String text15 = String.valueOf(ChatFormatting.RESET);
      String text16 = text2;
      String text17 = text15;
      String text18 = text14;
      String text19 = text4;
      String text20 = text13;
      String text21 = text12;
      String text22 = text11;
      String text23 = text;
      String text24 = text10;
      String text25 = text9;
      String text26 = text8;
      String text27 = text3;
      String text28 = text7;
      String text29 = text6;
      String text30 = text5
         + "[IRC] "
         + text29
         + text28
         + "("
         + text27
         + ") "
         + text26
         + text25
         + text24
         + text23
         + " "
         + text22
         + text21
         + text20
         + "["
         + text19
         + text18
         + "] "
         + text17
         + ": "
         + text16;
      if (Minecraft.getInstance().gui != null) {
         Minecraft.getInstance()
            .gui
            .getChat()
            .addMessage(Component.empty().append(TEXT).append(Component.literal(String.format(text30, ChatFormatting.WHITE)).setStyle(Style.EMPTY.withColor(ChatFormatting.RED))));
      }
   }
}
