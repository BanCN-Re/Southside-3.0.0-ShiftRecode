package dev.southside.gui;

import dev.southside.utils.player.MouseState;
import dev.southside.utils.math.Clamp;
import dev.southside.render.UIMatrixStack;
import dev.southside.utils.IPauseControlScreen;
import dev.southside.utils.WindowMetrics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import dev.southside.utils.MinecraftAccess;

public abstract class CustomScreen extends Screen implements IPauseControlScreen {
   public static final CustomScreen.Inner INNER = new CustomScreen.Inner();
   private final boolean restoreCurrentGuiOnClose;
   private int newGuiScale;
   private String unlocalizedName;
   private int guiScaleToRestore;
   private final Screen screenToRestore;
   private int lastMouseModifiers = 0;

   public CustomScreen(boolean flag, int n, String text) {
      super(Component.literal("one_config"));
      this.restoreCurrentGuiOnClose = flag;
      this.newGuiScale = n;
      this.unlocalizedName = text;
      this.guiScaleToRestore = -1;
      this.screenToRestore = flag ? INNER.getScreen() : null;
   }

   public CustomScreen(boolean flag, int n) {
      this(flag, n, null);
   }

   public CustomScreen(boolean flag, CustomScreen.Mode mode) {
      this(flag, mode.ordinal());
   }

   public CustomScreen(boolean flag, String text) {
      this(flag, 0, text);
   }

   public CustomScreen(boolean flag) {
      this(flag, 0, null);
   }

   public CustomScreen() {
      this(false, 0, null);
   }

   // These screens draw their own text fields, so SDL text input has to be switched on by hand.
   @Override
   public void added() {
      super.added();
      this.minecraft.textInputManager().startTextInput(this);
   }

   @Override
   public void removed() {
      this.minecraft.textInputManager().stopTextInput(this);
      super.removed();
   }

   public final void init() {
      this.performActionEx();
      this.performAction(this.width, this.height);
   }

   public void performActionEx() {
   }

   public void performAction(int n, int n2) {
      super.init();
   }

   public final void extractRenderState(GuiGraphicsExtractor context) {
      this.render(context, context.mouseX(), context.mouseY(), context.partialTicks());
   }

   public final void render(GuiGraphicsExtractor context, int n, int n2, float f) {
      this.render(new UIMatrixStack(), context, n, n2, f);
   }

   private void render(UIMatrixStack matrices, GuiGraphicsExtractor context, int n, int n2, float f) {
      UIMatrixStack.Inner.INSTANCE.getT(matrices, () -> {
         this.renderEx(context, n, n2, f);
         return null;
      });
   }

   public void renderEx(GuiGraphicsExtractor context, int n, int n2, float f) {
      this.renderAll(UIMatrixStack.Inner.INSTANCE.getUIMatrixStack(), context, n, n2, f);
   }

   public void renderAll(UIMatrixStack matrices, GuiGraphicsExtractor context, int n, int n2, float f) {
      matrices.getT(() -> {
         super.extractRenderState(context);
         return null;
      });
   }

   public final void extractBackground(GuiGraphicsExtractor context) {
      this.renderBackground(context, context.mouseX(), context.mouseY(), context.partialTicks());
   }

   public void renderBackground(GuiGraphicsExtractor context, int n, int n2, float f) {
      this.render(new UIMatrixStack(), context, f);
   }

   public final void render(UIMatrixStack matrices, GuiGraphicsExtractor context, float f) {
      UIMatrixStack.Inner.INSTANCE.getT(matrices, () -> {
         this.render(context, f);
         return null;
      });
   }

   public void render(GuiGraphicsExtractor context, float f) {
      this.renderEx(UIMatrixStack.Inner.INSTANCE.getUIMatrixStack(), context, f);
   }

   public void renderEx(UIMatrixStack matrices, GuiGraphicsExtractor context, float f) {
      matrices.getT(() -> {
         this.renderPanorama(context, f);
         return null;
      });
   }

   public void renderPanorama(GuiGraphicsExtractor context, float f) {
      if (this.minecraft.level == null) {
         super.extractPanorama(context);
      }
   }

   @Override
   public final boolean keyPressed(KeyEvent event) {
      this.performAction(event.key(), event.keycode(), event.modifiers());
      return true;
   }

   public void performAction(int n, int n2, int n3) {
      super.keyPressed(new KeyEvent(n, n2, n3, false));
   }

   @Override
   public final boolean keyReleased(KeyEvent event) {
      this.performActionEx(event.key(), event.keycode(), event.modifiers());
      return true;
   }

   public void performActionEx(int n, int n2, int n3) {
      super.keyReleased(new KeyEvent(n, n2, n3, false));
   }

   @Override
   public final boolean charTyped(CharacterEvent event) {
      this.performActionEx(event.codepoint(), 0);
      return true;
   }

   public void performActionEx(int n, int n2) {
      super.charTyped(new CharacterEvent(n));
   }

   @Override
   public final boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
      this.lastMouseModifiers = event.modifiers();
      this.onMouseClick(event.x(), event.y(), MouseState.fromSdl(event.button()));
      return true;
   }

   public void onMouseClick(double d, double d2, int n) {
      super.mouseClicked(new MouseButtonEvent(d, d2, new MouseButtonInfo(MouseState.toSdl(n), this.lastMouseModifiers)), false);
   }

   @Override
   public final boolean mouseReleased(MouseButtonEvent event) {
      this.lastMouseModifiers = event.modifiers();
      this.onMouseClickEx(event.x(), event.y(), MouseState.fromSdl(event.button()));
      return true;
   }

   public void onMouseClickEx(double d, double d2, int n) {
      super.mouseReleased(new MouseButtonEvent(d, d2, new MouseButtonInfo(MouseState.toSdl(n), this.lastMouseModifiers)));
   }

   @Override
   public final boolean mouseDragged(MouseButtonEvent event, double d3, double d4) {
      this.lastMouseModifiers = event.modifiers();
      this.mouseDraggedEx(event.x(), event.y(), MouseState.fromSdl(event.button()), d3, d4);
      return true;
   }

   public void mouseDraggedEx(double d, double d2, int n, double d3, double d4) {
      super.mouseDragged(new MouseButtonEvent(d, d2, new MouseButtonInfo(MouseState.toSdl(n), this.lastMouseModifiers)), d3, d4);
   }

   public final boolean mouseScrolled(double x, double y, double width, double height) {
      this.performAction(height);
      return true;
   }

   public void performAction(double d) {
   }

   public final void tick() {
      this.tickEx();
   }

   public void tickEx() {
      super.tick();
   }

   public final void onClose() {
      try {
         this.performAction();
      } finally {
         super.onClose();
      }
   }

   public void performAction() {
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldPause() {
      return this.isPauseScreen();
   }

   public final void performActionAlt() {
      INNER.setScreen(this.screenToRestore);
   }

   public static Screen getScreen() {
      return INNER.getScreen();
   }

   public static void openScreen(Screen screen) {
      INNER.setScreen(screen);
   }

   public final boolean isRestoreCurrentGuiOnClose() {
      return this.restoreCurrentGuiOnClose;
   }

   public int getNewGuiScale() {
      return this.newGuiScale;
   }

   public void setNewGuiScale(int n) {
      this.newGuiScale = n;
   }

   public String getUnlocalizedName() {
      return this.unlocalizedName;
   }

   public void setUnlocalizedName(String text) {
      this.unlocalizedName = text;
   }

   public static final class Inner {
      public Screen getScreen() {
         return MinecraftAccess.getMc().gui.screen();
      }

      public void setScreen(Screen screen) {
         MinecraftAccess.getMc().gui.setScreen(screen);
      }
   }

   public enum Mode {
      Auto,
      Small,
      Medium,
      Large,
      VeryLarge;

      private static final int DEFAULT_INT;

      public static CustomScreen.Mode fromOrdinal(int n) {
         return values()[n];
      }

      public static CustomScreen.Mode getMode() {
         return getMode(650);
      }

      public static CustomScreen.Mode getMode(int n) {
         if (DEFAULT_INT != -1) {
            return fromOrdinal(Clamp.clamp(DEFAULT_INT, 0, 4));
         }

         int windowWidth = WindowMetrics.getWindowWidth();
         int scaledHeight = WindowMetrics.getScaledHeight();
         int clamped = Clamp.clamp(windowWidth / n, 1, 4);
         int clamped2 = Clamp.clamp(scaledHeight / (n / 16 * 9), 1, 4);
         return fromOrdinal(Math.min(clamped, clamped2));
      }

      private static CustomScreen.Mode[] createValues() {
         return new CustomScreen.Mode[]{Auto, Small, Medium, Large, VeryLarge};
      }

      static {
         DEFAULT_INT = Integer.parseInt(System.getProperty("universal.gui.scale", "-1"));
      }
   }
}
