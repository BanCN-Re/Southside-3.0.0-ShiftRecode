package dev.southside.utils.math;

/** Stands in for the removed Mth.clamp; unlike Math.clamp it never throws when min exceeds max. */
public final class Clamp {
   private Clamp() {
   }

   public static int clamp(int value, int min, int max) {
      return Math.min(Math.max(value, min), max);
   }

   public static long clamp(long value, long min, long max) {
      return Math.min(Math.max(value, min), max);
   }

   public static float clamp(float value, float min, float max) {
      return value < min ? min : Math.min(value, max);
   }

   public static double clamp(double value, double min, double max) {
      return value < min ? min : Math.min(value, max);
   }
}
