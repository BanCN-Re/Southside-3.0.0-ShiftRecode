package dev.southside.utils;

import com.mojang.blaze3d.platform.Window;
import dev.southside.Southside;
import dev.southside.gui.SouthsideTitleScreen;
import dev.southside.module.impl.client.ClientSettings;
import dev.southside.render.MenuSceneRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import dev.southside.render.ImeOverlayManager;
import dev.southside.render.MenuOverlayRenderer;

public final class CustomMenuController {
   private static final int DEFAULT_INT = 440;
   private static boolean active;

   private CustomMenuController() {
   }

   public static ClientSettings getClientSettings() {
      return Southside.INSTANCE != null && Southside.INSTANCE.getModuleManager() != null
         ? Southside.INSTANCE.getModuleManager().getModule(ClientSettings.class)
         : null;
   }

   public static boolean isValid() {
      ClientSettings clientSettings = getClientSettings();
      return clientSettings != null && (Boolean)clientSettings.customMainMenu.getValue();
   }

   public static boolean isCustomScreen(Screen screen) {
      return screen instanceof SouthsideTitleScreen && Minecraft.getInstance().level == null && isValid();
   }

   public static Screen getScreen(Screen screen, Screen screen2) {
      if (Minecraft.getInstance().level != null) {
         return (Screen)screen2;
      }

      if ((screen2 == null || screen2 instanceof TitleScreen) && isValid()) {
         screen2 = new SouthsideTitleScreen();
      } else if (screen2 instanceof SouthsideTitleScreen && !isValid()) {
         screen2 = new TitleScreen();
      }

      if (screen instanceof SouthsideTitleScreen || screen2 instanceof SouthsideTitleScreen) {
         MenuSceneRenderer.INSTANCE.performAction();
      }

      if (isCustomScreen((Screen)screen2)) {
         getMenuScreenLayout((Screen)screen2).performAction();
      }

      return (Screen)screen2;
   }

   public static boolean isActive() {
      return active;
   }

   public static MenuScreenLayout getMenuScreenLayout(Screen screen) {
      return ((IMenuScreenExt)screen).menuPage();
   }

   public static int computeInt(Screen screen, int n) {
      return isCustomScreen(screen) ? 440 : n;
   }

   public static int computeIntEx(Screen screen, int n) {
      return isCustomScreen(screen) ? getEntryEx(screen).getPageHeight() : n;
   }

   public static CustomMenuController.Entry getEntryExEx(Screen screen) {
      return getEntryEx(screen);
   }

   private static CustomMenuController.Entry getEntryEx(Screen screen) {
      Window window = Minecraft.getInstance().getWindow();
      float f = Math.max(8.0F, Math.min(24.0F, window.getGuiScaledHeight() * 0.055F));
      float f2 = Math.min(window.getGuiScaledWidth() * 0.48F, window.getGuiScaledHeight() * 1.22F);
      f2 = Math.max(120.0F, Math.min(f2, window.getGuiScaledWidth() - f * 2.0F));
      float f3 = Math.max(80.0F, window.getGuiScaledHeight() - f * 2.0F);
      float f4 = f2 / 440.0F;
      return new CustomMenuController.Entry(f, f, f2, f3, f4, Math.round(f3 / f4));
   }

   public static void openScreen(Screen screen, GuiGraphics context, int n, int n2, float f) {
      Minecraft instance = Minecraft.getInstance();
      Window window = instance.getWindow();
      double d = computeDouble(instance.mouseHandler.xpos(), window.getScreenWidth(), window.getGuiScaledWidth());
      double d2 = computeDouble(instance.mouseHandler.ypos(), window.getScreenHeight(), window.getGuiScaledHeight());
      CustomMenuController.Entry entryEx = getEntryEx(screen);
      MenuSceneRenderer.INSTANCE.render(context, (float)d, (float)d2, !entryEx.isValid(d, d2));
      MenuOverlayRenderer.clear();
      context.pose().pushMatrix();
      context.pose().translate(entryEx.x, entryEx.y);
      context.pose().scale(entryEx.scale, entryEx.scale);
      boolean flag = active;
      active = true;
      context.enableScissor(0, 0, 440, entryEx.pageHeight);

      try {
         getMenuScreenLayout(screen).render(context, (int)Math.floor(entryEx.computeDouble(d)), (int)Math.floor(entryEx.computeDoubleEx(d2)));
         MenuOverlayRenderer.save(context);
      } finally {
         active = flag;
         context.disableScissor();
         context.pose().popMatrix();
      }

      if (screen instanceof SouthsideTitleScreen) {
         MenuOverlayRenderer.setScreenRect((ScreenRectangle)null);
         SkyblockJoinButton.render(context, screen, (float)d, (float)d2);
         MenuOverlayRenderer.save(context);
      }

      ImeOverlayManager.INSTANCE.render(context);
   }

   private static double computeDouble(double d, int n, int n2) {
      if (n > 0 && Double.isFinite(d)) {
         double d2 = d / n * n2;
         return Double.isFinite(d2) && Float.isFinite((float)d2) ? d2 : n2 * 0.5;
      } else {
         return n2 * 0.5;
      }
   }

   public static boolean isValid(Screen screen, double d, double d2, int n) {
      screen.clearFocus();
      ImeOverlayManager.INSTANCE.performActionImpl();
      return n == 0 && screen instanceof SouthsideTitleScreen && SkyblockJoinButton.isValid(screen, d, d2)
         ? true
         : MenuSceneRenderer.INSTANCE.isValid(d, d2, n);
   }

   public record Entry(float x, float y, float width, float height, float scale, int pageHeight) {

      public double computeDouble(double d) {
         return (d - this.x) / this.scale;
      }

      public double computeDoubleEx(double d) {
         return (d - this.y) / this.scale;
      }

      public boolean isValid(double x2, double y2) {
         return x2 >= this.x && x2 < this.x + this.width && y2 >= this.y && y2 < this.y + this.height;
      }

      public float getX() {
         return this.x;
      }

      public float getY() {
         return this.y;
      }

      public float getWidth() {
         return this.width;
      }

      public float getHeight() {
         return this.height;
      }

      public float getScale() {
         return this.scale;
      }

      public int getPageHeight() {
         return this.pageHeight;
      }
   }
}
