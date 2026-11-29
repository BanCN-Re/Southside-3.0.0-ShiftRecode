package dev.southside.utils;

import com.google.gson.JsonObject;
import dev.southside.auth.IrcMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.HoverEvent.Action;

public class IrcHoverEvent {
   public IrcHoverEvent.Mode action;
   public IrcMessage content;

   public IrcHoverEvent(IrcHoverEvent.Mode mode, IrcMessage ircMessage) {
      this.action = mode;
      this.content = ircMessage;
   }

   public HoverEvent getHoverEvent() {
      return new HoverEvent.ShowText(this.content.getTextEx());
   }

   public static IrcHoverEvent getIrcHoverEvent(JsonObject json) {
      IrcHoverEvent.Mode mode = IrcHoverEvent.Mode.getMode(json.get("1").getAsInt());
      IrcMessage ircMessage = IrcMessage.getIrcMessage(json.get("2").getAsJsonObject());
      return new IrcHoverEvent(mode, ircMessage);
   }

   public enum Mode {
      SHOW_TEXT(true, Action.SHOW_TEXT);

      public final String name = "SHOW_TEXT";
      public final int id = 0;
      public final boolean enabled;
      public final Action hoverEventAction;

      public static IrcHoverEvent.Mode getMode(int n) {
         for (IrcHoverEvent.Mode mode : values()) {
            if (mode.id == n) {
               return mode;
            }
         }

         return null;
      }

      public String getName() {
         return this.name;
      }

      public static IrcHoverEvent.Mode getMode(String text) {
         return Enum.valueOf(IrcHoverEvent.Mode.class, text);
      }

      public boolean isEnabled() {
         return this.enabled;
      }

      Mode(boolean flag, Action action) {
         this.enabled = flag;
         this.hoverEventAction = action;
      }

      public Action getHoverEventAction() {
         return this.hoverEventAction;
      }

      @Override
      public String toString() {
         return "<action " + this.name + ">";
      }

      // $VF: synthetic method
      private static IrcHoverEvent.Mode[] createValues() {
         return new IrcHoverEvent.Mode[]{SHOW_TEXT};
      }
   }
}
