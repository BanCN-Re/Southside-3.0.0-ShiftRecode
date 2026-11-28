package dev.southside.manager;

import dev.southside.auth.IrcClient;
import dev.southside.auth.IrcMessage;
import dev.southside.auth.IrcState;
import dev.southside.auth.IrcUser;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.ClientWorldEvent;
import dev.southside.event.events.ConnectionEvent;
import dev.southside.event.events.WorldJoinEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.EntityAddEvent;
import dev.southside.event.events.MessageEvent;
import dev.southside.event.events.DisconnectEvent;
import dev.southside.event.events.StateEvent;
import dev.southside.module.impl.client.ClientSettings;
import dev.southside.module.impl.render.NameProtect;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.IText;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket.ActionType;
import net.minecraft.world.entity.player.Player;

public final class IRCManager implements IMinecraft {
   public static final IRCManager INSTANCE = new IRCManager();
   public static final Map<IrcUser, String> stringMap = new ConcurrentHashMap<>();

   private IRCManager() {
   }

   public static boolean contains(String text, IrcUser ircUser) {
      return ircUser.getUuids().contains(text);
   }

   public static IrcUser getIrcUser(String text) {
      return IrcState.ircUsersSet.stream().filter(ircUser -> contains(text, ircUser)).findFirst().orElse(null);
   }

   public static IrcUser getIrcUser() {
      return mc.player == null ? null : getIrcUser(mc.player.getUUID().toString());
   }

   @EventTarget
   public void onConnection(ConnectionEvent connectionEvent) {
      if (connectionEvent.packet instanceof ClientboundPlayerInfoUpdatePacket playerListS2CPacket) {
         for (Entry entry : playerListS2CPacket.entries()) {
            if (entry != null && entry.profile() != null && entry.profile().getId() != null) {
               IrcUser ircUser = getIrcUser(entry.profile().getId().toString());
               if (ircUser != null && NameProtect.isValidEx()) {
                  stringMap.put(ircUser, entry.profile().getName());
               }
            }
         }
      }
   }

   @EventTarget
   public void onEntityEvent3(EntityAddEvent entityAddEvent) {
      if (NameProtect.isValidEx() && entityAddEvent.entity instanceof Player player) {
         IrcUser ircUser = getIrcUser(player.getUUID().toString());
         if (ircUser != null) {
            stringMap.put(ircUser, player.getGameProfile().name());
         }
      }
   }

   public boolean matches(String text) {
      if (text != null && !text.isBlank()) {
         if (text.codePointCount(0, text.length()) > 255) {
            text = text.substring(0, text.offsetByCodePoints(0, 255));
         }

         IrcClient instance = IrcClient.getINSTANCE();
         if (instance.isValid() && instance.matches(text)) {
            return true;
         }

         IText.performActionEx(Component.literal("IRC 尚未连接，消息未发送。"));
         return false;
      } else {
         return false;
      }
   }

   @EventTarget
   public void onClientWorld(ClientWorldEvent clientWorldEvent) {
      stringMap.clear();
   }

   @EventTarget
   public void onCustomEvent4(WorldJoinEvent worldJoinEvent) {
      IrcState.performAction();
   }

   @EventTarget
   public void onMinecraftClientEvent3(DisconnectEvent disconnectEvent) {
      IrcClient instance = IrcClient.getINSTANCE();
      if (instance.isValid()) {
         instance.isValidEx();
      }

      stringMap.clear();
   }

   @EventTarget
   public void onMessage(MessageEvent messageEvent) {
      if ((Boolean)ClientSettings.enableIrcChat.getValue() && (Boolean)ClientSettings.ircFastChat.getValue()) {
         String message = messageEvent.message;
         String text = (String)ClientSettings.ircChatPrefix.getValue();
         if (!text.isEmpty() && message.startsWith(text)) {
            this.matches(message.substring(text.length()));
            messageEvent.cancel();
         }
      }
   }

   @EventTarget
   public void onState(StateEvent stateEvent) {
      if (stateEvent.getState().equals(Stage.PRE)) {
         IrcMessage ircMessage;
         while ((ircMessage = IrcState.queue.poll()) != null) {
            if ((Boolean)ClientSettings.enableIrcChat.getValue()) {
               MutableComponent text = Component.empty()
                  .withStyle(ChatFormatting.GRAY)
                  .append("[")
                  .append(Component.literal("IRC").withStyle(ChatFormatting.GOLD))
                  .append("] ")
                  .append(ircMessage.getTextEx());
               if (Minecraft.getInstance().gui != null) {
                  Minecraft.getInstance().gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(text));
               }
            }
         }
      }
   }

   @EventTarget
   public void onDirection(DirectionEvent directionEvent) {
      if (directionEvent.isValid()
         && directionEvent.getPacket() instanceof ServerboundInteractPacket playerInteractEntityC2SPacket
         && playerInteractEntityC2SPacket.action.getType().equals(ActionType.ATTACK)
         && mc.level != null
         && mc.level.getEntity(playerInteractEntityC2SPacket.entityId) instanceof Player player) {
         IrcUser ircUser = getIrcUser();
         IrcUser ircUser2 = getIrcUser(player.getUUID().toString());
         if (ircUser != null && ircUser2 != null && (!(Boolean)ClientSettings.ircAllowPvp.getValue() || !ircUser2.isPvp())) {
            directionEvent.setCancelled(true);
         }
      }
   }
}
