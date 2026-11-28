package dev.southside.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class ChatHelper {
   public static void addMessage(String text) {
      Minecraft.getInstance().gui.getChat().addMessage(Component.literal(text));
   }

   public static void sendChatMessage(String text) {
      MinecraftAccess.getMc().player.connection.sendChat(text);
   }
}
