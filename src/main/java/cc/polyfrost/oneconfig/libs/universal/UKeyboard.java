package cc.polyfrost.oneconfig.libs.universal;

import com.mojang.blaze3d.platform.InputConstants;
import dev.southside.utils.MinecraftAccess;
import net.minecraft.client.input.KeyEvent;
import dev.southside.utils.player.MouseState;

public final class UKeyboard {
   public static final int DEFAULT_INT = -100;

   private UKeyboard() {
   }

   public static boolean isKeyDown(int n) {
      if (n == 0 || n == -1) {
         return false;
      } else if (n <= -96) {
         int n2 = n - -100;
         return MouseState.isDown(n2);
      } else {
         return InputConstants.isKeyDown(n);
      }
   }

   public static boolean hasControlDown() {
      return MinecraftAccess.getMc().hasControlDown();
   }

   public static boolean hasShiftDown() {
      return MinecraftAccess.getMc().hasShiftDown();
   }

   public static boolean hasAltDown() {
      return MinecraftAccess.getMc().hasAltDown();
   }

   public static boolean isKeyDownEx(int n) {
      return n == InputConstants.KEY_X && hasControlDown() && !hasShiftDown() && !hasAltDown();
   }

   public static String getKeyName(int n, int n2) {
      if (n <= -96) {
         int n3 = n - -100;

         return switch (n3) {
            case 0 -> "Mouse Left";
            case 1 -> "Mouse Right";
            case 2 -> "Mouse Middle";
            default -> "Mouse " + (n3 + 1);
         };
      } else {
         return InputConstants.getKey(new KeyEvent(n, n2, 0, false)).getDisplayName().getString();
      }
   }
}
