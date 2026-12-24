package dev.southside.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Orders the client's immediate-mode drawing against the vanilla GUI. 26.x collects the whole GUI
 * before the world is rendered, so anything painted directly during that phase would be overwritten.
 * Such drawing is queued here: HUD drawing runs before the vanilla GUI is rendered (so vanilla
 * items and text stay on top of it), screen drawing runs after (so it covers the screen backdrop).
 */
public final class GuiLayers {
   private static final List<Runnable> BELOW_GUI = new ArrayList<>();
   private static final List<Runnable> ABOVE_GUI = new ArrayList<>();
   private static List<Runnable> collecting;
   private static boolean worldPresent;

   private GuiLayers() {
   }

   public static void beginExtraction(boolean inWorld) {
      worldPresent = inWorld;
      BELOW_GUI.clear();
      ABOVE_GUI.clear();
      // Without a world the backdrop is drawn by the GUI pass itself, so nothing may go below it.
      collecting = inWorld ? BELOW_GUI : ABOVE_GUI;
   }

   public static void beginScreen() {
      collecting = ABOVE_GUI;
   }

   public static void endExtraction() {
      collecting = null;
   }

   /** Keeps what {@code body} draws beneath the vanilla GUI even while a screen is being collected. */
   public static void underlay(Runnable body) {
      List<Runnable> previous = collecting;
      if (previous == null || !worldPresent) {
         body.run();
         return;
      }

      collecting = BELOW_GUI;
      try {
         body.run();
      } finally {
         collecting = previous;
      }
   }

   /** Runs {@code draw} now, or queues it if the GUI is still being collected. */
   public static void draw(Runnable draw) {
      if (collecting == null) {
         draw.run();
      } else {
         collecting.add(draw);
      }
   }

   public static void renderBelowGui() {
      run(BELOW_GUI);
   }

   public static void renderAboveGui() {
      run(ABOVE_GUI);
   }

   private static void run(List<Runnable> queue) {
      queue.forEach(Runnable::run);
      queue.clear();
   }
}
