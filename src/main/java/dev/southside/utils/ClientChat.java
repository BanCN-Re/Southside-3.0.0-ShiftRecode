package dev.southside.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Packet listeners run on the network thread, and adding a chat line may upload glyphs, so it is moved to the render thread. */
public final class ClientChat {
   private ClientChat() {
   }

   public static void print(Component text) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.gui != null) {
            mc.gui.hud.getChat().addClientSystemMessage(text);
         }
      });
   }
}
