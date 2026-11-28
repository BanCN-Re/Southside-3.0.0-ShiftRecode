package dev.southside.utils;

import net.minecraft.client.player.LocalPlayer;

public class ServerPlatformImpl implements IServerPlatform {
   @Override
   public boolean isValid() {
      return MinecraftAccess.getClientWorld() != null && !MinecraftAccess.getMc().isLocalServer();
   }

   @Override
   public boolean isValidEx() {
      return MinecraftAccess.getMc().player != null;
   }

   @Override
   public String getDisplayText() {
      LocalPlayer player = MinecraftAccess.getMc().player;
      return player == null ? null : player.connection.serverBrand();
   }
}
