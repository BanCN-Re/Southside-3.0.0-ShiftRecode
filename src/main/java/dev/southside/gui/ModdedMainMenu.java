package dev.southside.gui;

import dev.southside.Southside;
import dev.southside.patch.DllBootstrap;
import dev.southside.utils.ImageAsset;
import dev.southside.utils.NanoVGHelper;
import dev.southside.utils.OneConfigFonts;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.nanovg.NanoVG;

public class ModdedMainMenu extends Screen {
   private final long fadeStartNanos = System.nanoTime();
   private int currentBackground = 0;
   private final ImageAsset[] backgrounds;
   private final List<GuiMenuButton> menuButtons = new ArrayList<>();

   public ModdedMainMenu() {
      super(Component.literal("Main Menu"));
      this.backgrounds = new ImageAsset[]{
         new ImageAsset("/assets/southside/main_menu/background1.jpg", NanoVG.NVG_IMAGE_GENERATE_MIPMAPS),
         new ImageAsset("/assets/southside/main_menu/background2.jpg", NanoVG.NVG_IMAGE_GENERATE_MIPMAPS)
      };
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }

   @Override
   protected void init() {
      super.init();
      this.menuButtons.clear();
      int j = this.height / 4 + 10;
      this.addSingleplayerMultiplayerButtons(j, 20);
   }

   private void addSingleplayerMultiplayerButtons(int baseY, int step) {
      int x = this.width / 2 - 150 / 2;
      int buttonWidth = 63;
      int buttonHeight = 17;
      this.addMenuButton(
         new GuiMenuButton(
            x,
            baseY + step,
            buttonWidth,
            buttonHeight,
            Component.translatable("menu.singleplayer"),
            () -> this.minecraft.gui.setScreen(new SelectWorldScreen(this))
         )
      );
      this.addMenuButton(
         new GuiMenuButton(
            x,
            baseY + step * 3,
            buttonWidth,
            buttonHeight,
            Component.translatable("menu.multiplayer"),
            () -> this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this))
         )
      );
      this.addMenuButton(
         new GuiMenuButton(
            x,
            baseY + step * 5,
            buttonWidth,
            buttonHeight,
            Component.translatable("menu.options"),
            () -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options))
         )
      );
      this.addMenuButton(
         new GuiMenuButton(
            x,
            baseY + step * 7,
            buttonWidth,
            buttonHeight,
            Component.translatable("menu.quit"),
            () -> this.minecraft.stop()
         )
      );
   }

   private void addMenuButton(GuiMenuButton button) {
      this.menuButtons.add(button);
      this.addRenderableWidget(button);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == InputConstants.KEY_LEFT) {
         this.currentBackground = this.currentBackground <= 0 ? this.backgrounds.length - 1 : this.currentBackground - 1;
         return true;
      }
      if (event.key() == InputConstants.KEY_RIGHT) {
         this.currentBackground = (this.currentBackground + 1 >= this.backgrounds.length) ? 0 : this.currentBackground + 1;
         return true;
      }
      return super.keyPressed(event);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor guiGraphics) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
      if (!Southside.isRuntimeReady()) {
         DllBootstrap.ensureClientInitialized();
         if (!Southside.isRuntimeReady()) {
            super.extractRenderState(guiGraphics);
            return;
         }
      }

      double elapsedSeconds = (System.nanoTime() - this.fadeStartNanos) / 1.0E9;
      double cycle = (elapsedSeconds * 0.7) % 2.0;
      double value = cycle <= 1.0 ? cycle : 2.0 - cycle;
      if (value <= 0.05) {
         value = 0.05;
      }
      double finalValue = value;

      NanoVGHelper nanovg = NanoVGHelper.INSTANCE;
      nanovg.performAction(true, vg -> {
         nanovg.draw(vg, this.backgrounds[this.currentBackground], 0.0F, 0.0F, this.width, this.height);
         float titleWidth = nanovg.getTextWidth(vg, Southside.CLIENT_NAME, 50.0F, OneConfigFonts.BOLD);
         nanovg.drawTextEx(
            vg,
            Southside.CLIENT_NAME,
            (this.width / 2.0F) - (titleWidth / 2.0F),
            80.0F,
            new Color(255, 255, 255, (int)(255.0 * finalValue)).getRGB(),
            50.0F,
            OneConfigFonts.BOLD
         );
         for (GuiMenuButton button : this.menuButtons) {
            button.renderNanoVG(vg);
         }
      });

      super.extractRenderState(guiGraphics);
   }
}
