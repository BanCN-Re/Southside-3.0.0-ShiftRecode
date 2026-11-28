package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import dev.southside.module.impl.render.PlayerAppearance;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.User.Type;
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

   public PlayerSkin getSkinTextures() {
      Minecraft instance = Minecraft.getInstance();
      User session2 = instance.getUser();
      GameProfile gameProfile = instance.getGameProfile();
      if (this.session != session2 || !gameProfile.equals(this.profile)) {
         this.session = session2;
         this.profile = gameProfile;
         this.accountSkin = session2.getType() == Type.LEGACY
            ? () -> DefaultPlayerSkin.get(gameProfile)
            : () -> instance.getSkinManager().createLookup(gameProfile, false).get();
      }

      PlayerSkin skinTextures = this.accountSkin.get();
      if (session2.getType() != Type.LEGACY) {
         return skinTextures;
      }

      PlayerAppearance playerAppearance = Southside.INSTANCE.getModuleManager().getModule(PlayerAppearance.class);
      return playerAppearance == null
         ? skinTextures
         : PlayerSkin.insecure(new ClientAsset.ResourceTexture(playerAppearance.getId(), playerAppearance.getId()), null, null, skinTextures.model());
   }
}
