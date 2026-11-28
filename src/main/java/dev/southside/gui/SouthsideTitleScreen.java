package dev.southside.gui;

import com.google.gson.annotations.SerializedName;
import dev.southside.utils.IASCompat;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

public final class SouthsideTitleScreen extends Screen {
   @SerializedName("contentTop")
   private int contentTop;

   public SouthsideTitleScreen() {
      super(Component.literal("Southside"));
   }

   protected void init() {
      this.contentTop = Math.max(20, (this.height - 285) / 2);
      int n = this.contentTop + 66;
      byte b = 34;
      int n2 = this.width - b * 2;
      this.addRenderableWidget(
         Button.builder(Component.translatable("menu.singleplayer"), buttonWidget -> this.minecraft.setScreen(new SelectWorldScreen(this)))
            .bounds(b, n, n2, 32)
            .build()
      );
      this.addRenderableWidget(
         Button.builder(
               Component.translatable("menu.multiplayer"),
               buttonWidget2 -> this.minecraft
                  .setScreen((Screen)(this.minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)))
            )
            .bounds(b, n + 40, n2, 32)
            .build()
      );
      this.addRenderableWidget(
         Button.builder(Component.translatable("menu.options"), buttonWidget3 -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options)))
            .bounds(b, n + 80, n2, 32)
            .build()
      );
      int n3 = n + 120;
      if (ModList.get().isLoaded("ias")) {
         this.addRenderableWidget(
            Button.builder(Component.literal("账号管理"), buttonWidget4 -> this.minecraft.setScreen(IASCompat.getScreen(this))).bounds(b, n3, n2, 32).build()
         );
         n3 += 40;
      }

      this.addRenderableWidget(Button.builder(Component.translatable("menu.quit"), buttonWidget5 -> this.minecraft.stop()).bounds(b, n3, n2, 32).build());
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
