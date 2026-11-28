package dev.southside.mixin.entity;

import com.mojang.authlib.GameProfile;
import dev.southside.Southside;
import dev.southside.module.impl.render.PlayerAppearance;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class MixinPlayerListEntry {
   @Unique
   private static boolean shouldUseDefaultSkins() {
      if (!Minecraft.getInstance().isLocalServer() && Minecraft.getInstance().level != null) {
         PlayerTabOverlay playerListHud = Minecraft.getInstance().gui.getTabList();
         if (playerListHud == null) {
            return false;
         }

         Component header = playerListHud.header;
         return header != null && header.getString().toLowerCase(Locale.ROOT).contains("布吉岛");
      } else {
         return false;
      }
   }

   @Inject(
      method = "getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;",
      at = @At("TAIL"),
      cancellable = true
   )
   private void onGetSkinTexturesTail(CallbackInfoReturnable<PlayerSkin> cir) {
      if (Minecraft.getInstance().player != null) {
         PlayerAppearance playerAppearance = Southside.INSTANCE.getModuleManager().getModule(PlayerAppearance.class);
         if (playerAppearance.isEnabled()) {
            PlayerInfo playerListEntry = (PlayerInfo)(Object)this;
            if (playerListEntry.getProfile().id().equals(Minecraft.getInstance().player.getGameProfile().id())) {
               if (playerAppearance.getCapeTexture() != null) {
                  PlayerSkin returnValue = (PlayerSkin)cir.getReturnValue();
                  ClientAsset.Texture body = playerAppearance.playerSkin.getValue()
                     ? new ClientAsset.ResourceTexture(playerAppearance.getSkinTexture(), playerAppearance.getSkinTexture())
                     : returnValue.body();
                  ClientAsset.Texture cape = playerAppearance.clientCape.getValue()
                     ? new ClientAsset.ResourceTexture(playerAppearance.getCapeTexture(), playerAppearance.getCapeTexture())
                     : returnValue.cape();
                  ClientAsset.Texture elytra = playerAppearance.clientCape.getValue()
                     ? new ClientAsset.ResourceTexture(playerAppearance.getCapeTexture(), playerAppearance.getCapeTexture())
                     : returnValue.elytra();
                  PlayerModelType model = playerAppearance.playerSkin.getValue() ? PlayerModelType.SLIM : returnValue.model();
                  boolean flag = returnValue.secure();
                  cir.setReturnValue(new PlayerSkin(body, cape, elytra, model, flag));
               }
            }
         }
      }
   }

   @Inject(
      method = "createSkinLookup(Lcom/mojang/authlib/GameProfile;)Ljava/util/function/Supplier;",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void onTexturesSupplierHead(GameProfile gameProfile, CallbackInfoReturnable<Supplier<PlayerSkin>> cir) {
      if (shouldUseDefaultSkins()) {
         PlayerSkin skinTextures = DefaultPlayerSkin.get(gameProfile);
         cir.setReturnValue((Supplier<PlayerSkin>)() -> skinTextures);
         cir.cancel();
      }
   }
}
