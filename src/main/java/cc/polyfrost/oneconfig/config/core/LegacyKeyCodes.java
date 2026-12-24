package cc.polyfrost.oneconfig.config.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Translates keyboard codes saved by versions before 26.4 (GLFW) to SDL scancodes. Negative values are
 * unbound or mouse buttons in the client's own numbering and are kept as they are.
 */
public final class LegacyKeyCodes {
   private static final Map<Integer, Integer> GLFW_TO_SDL = new HashMap<>();

   static {
      // Runs of consecutive codes: first GLFW code, first SDL scancode, length.
      int[][] runs = {
         {49, 30, 9}, {65, 4, 26}, {290, 58, 12}, {302, 104, 12}, {321, 89, 9}
      };
      for (int[] run : runs) {
         for (int i = 0; i < run[2]; i++) {
            GLFW_TO_SDL.put(run[0] + i, run[1] + i);
         }
      }

      int[][] single = {
         {32, 44}, {39, 52}, {44, 54}, {45, 45}, {46, 55}, {47, 56}, {48, 39}, {59, 51}, {61, 46},
         {91, 47}, {92, 49}, {93, 48}, {96, 53}, {162, 100},
         {256, 41}, {257, 40}, {258, 43}, {259, 42}, {260, 73}, {261, 76}, {262, 79}, {263, 80},
         {264, 81}, {265, 82}, {266, 75}, {267, 78}, {268, 74}, {269, 77},
         {280, 57}, {281, 71}, {282, 83}, {283, 70}, {284, 72},
         {320, 98}, {330, 99}, {331, 84}, {332, 85}, {333, 86}, {334, 87}, {335, 88}, {336, 103},
         {340, 225}, {341, 224}, {342, 226}, {343, 227}, {344, 229}, {345, 228}, {346, 230}, {347, 231}, {348, 101}
      };
      for (int[] pair : single) {
         GLFW_TO_SDL.put(pair[0], pair[1]);
      }
   }

   private LegacyKeyCodes() {
   }

   /** Returns 0 (unbound) for a keyboard code without an SDL equivalent. */
   public static int toSdl(int code) {
      return code <= 0 ? code : GLFW_TO_SDL.getOrDefault(code, 0);
   }
}
