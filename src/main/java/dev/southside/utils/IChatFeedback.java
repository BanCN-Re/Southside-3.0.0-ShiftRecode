package dev.southside.utils;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public interface IChatFeedback {
   default void applyText(String text, Object... objArray) {
      this.applyText(text, null, objArray);
   }

   default void applyTextEx(String text, Object... objArray) {
      this.applyText(text, ChatFormatting.RED, objArray);
   }

   default void applyTextAlt(String text, Object... objArray) {
      this.applyText(text, ChatFormatting.GRAY, objArray);
   }

   default void applyTextImpl(String text, Object... objArray) {
      this.applyTextEx(text, null, objArray);
   }

   default void applyTextDirect(String text, Object... objArray) {
      this.applyTextEx(text, null, objArray);
   }

   default void applyTextSafe(String text, Object... objArray) {
      this.applyTextEx(text, ChatFormatting.RED, objArray);
   }

   default void applyTextCustom(String text, Object... objArray) {
      this.applyTextEx(text, ChatFormatting.RED, objArray);
   }

   default void applyTextWithOffset(String text, Object... objArray) {
      this.applyTextEx(text, ChatFormatting.GRAY, objArray);
   }

   private void applyText(String text, ChatFormatting formatting, Object[] objArray) {
      if (text != null && Minecraft.getInstance().gui != null) {
         ChatComponent chatHud = Minecraft.getInstance().gui.getChat();
         MutableComponent text2 = Component.empty().append(IText.TEXT);
         MutableComponent text3 = Component.literal(String.format(text, objArray));
         if (formatting != null) {
            text3.setStyle(Style.EMPTY.withColor(formatting));
         }

         chatHud.addMessage(text2.append(text3));
      }
   }

   private void applyTextEx(String text, ChatFormatting formatting, Object[] objArray) {
      if (text != null && Minecraft.getInstance().gui != null) {
         ChatComponent chatHud = Minecraft.getInstance().gui.getChat();
         MutableComponent text2 = Component.empty().append(IText.TEXT);

         for (Object obj : objArray) {
            text = text.replaceFirst("\\{}", obj != null ? obj.toString() : "null");
         }

         MutableComponent text3 = Component.literal(text);
         if (formatting != null) {
            text3.setStyle(Style.EMPTY.withColor(formatting));
         }

         chatHud.addMessage(text2.append(text3));
      }
   }
}
