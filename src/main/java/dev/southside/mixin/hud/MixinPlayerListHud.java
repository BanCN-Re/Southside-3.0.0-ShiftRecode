package dev.southside.mixin.hud;

import dev.southside.Southside;
import dev.southside.auth.IrcUser;
import dev.southside.manager.FriendManager;
import dev.southside.manager.IRCManager;
import dev.southside.module.impl.misc.AntiBot;
import dev.southside.module.impl.misc.Teams;
import dev.southside.module.impl.render.NameProtect;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerTabOverlay.class)
public abstract class MixinPlayerListHud {
   @Redirect(
      method = "render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;"
      )
   )
   private Component renderPlayerNameWithTags(PlayerTabOverlay playerListHud, PlayerInfo playerListEntry) {
      Component playerName = playerListHud.getNameForDisplay(playerListEntry);
      Southside southside = Southside.INSTANCE;
      Minecraft instance = Minecraft.getInstance();
      if (southside != null && instance != null) {
         FriendManager friendManager = southside.getFriendManager();
         UUID uuid = playerListEntry.getProfile() != null ? playerListEntry.getProfile().id() : null;
         String text = playerListEntry.getProfile() != null ? playerListEntry.getProfile().name() : null;
         Player player = instance.level != null && uuid != null ? instance.level.getPlayerByUUID(uuid) : null;
         IrcUser ircUser = IRCManager.getIrcUser(playerListEntry.getProfile().id().toString());
         boolean flag = player != null && AntiBot.isBot(player);
         boolean flag2 = friendManager != null && text != null && friendManager.friends.contains(text);
         boolean flag3 = player != null && Teams.isValidTarget(player);
         if (ircUser == null && !flag && !flag2 && !flag3) {
            return playerName;
         }

         MutableComponent text2 = Component.empty();
         if (ircUser != null) {
            text2.append(Component.literal("[").withStyle(ChatFormatting.GRAY))
               .append(Component.literal(ircUser.getUsername()).withStyle(ChatFormatting.AQUA))
               .append(Component.literal("] ").withStyle(ChatFormatting.GRAY));
            if (NameProtect.isValidEx()) {
               IRCManager.stringMap.put(ircUser, playerListEntry.getProfile().name());
            }
         }

         if (flag) {
            text2.append(Component.literal("[Bot] ").withStyle(ChatFormatting.RED));
         }

         if (flag2) {
            text2.append(Component.literal("[Friend] ").withStyle(ChatFormatting.GREEN));
         }

         if (flag3) {
            text2.append(Component.literal("[Team] ").withStyle(ChatFormatting.GREEN));
         }

         return text2.append(playerName.copy());
      } else {
         return playerName;
      }
   }
}
