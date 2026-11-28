package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import dev.southside.module.impl.render.PlayerAppearance;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;

public final class PlayerSkinProfile {
   @SerializedName("profile")
   private GameProfile profile;
   @SerializedName("session")
   private User session;
   @SerializedName("accountSkin")
   private Supplier<PlayerSkin> accountSkin;

   private static boolean isOfflineAccount(User user) {
      String token = user.getAccessToken();
      return token == null || token.isEmpty() || "0".equals(token);
   }

   public PlayerSkin getSkinTextures() {
      Minecraft instance = Minecraft.getInstance();
      User session2 = instance.getUser();
      GameProfile gameProfile = instance.getGameProfile();
      boolean offline = isOfflineAccount(session2);
      if (this.session != session2 || !gameProfile.equals(this.profile)) {
         this.session = session2;
         this.profile = gameProfile;
         this.accountSkin = offline
            ? () -> DefaultPlayerSkin.get(gameProfile)
            : () -> instance.getSkinManager().createLookup(gameProfile, false).get();
      }

      PlayerSkin skinTextures = this.accountSkin.get();
      if (!offline) {
         return skinTextures;
      }

      PlayerAppearance playerAppearance = Southside.INSTANCE.getModuleManager().getModule(PlayerAppearance.class);
      return playerAppearance == null
         ? skinTextures
         : PlayerSkin.insecure(new ClientAsset.ResourceTexture(playerAppearance.getId(), playerAppearance.getId()), null, null, skinTextures.model());
   }
}
