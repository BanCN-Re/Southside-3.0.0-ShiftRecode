package dev.southside.utils.player;

import java.nio.FloatBuffer;
import org.lwjgl.sdl.SDLMouse;

/** Polls mouse buttons using the client's zero-based numbering: 0 left, 1 right, 2 middle, 3+ side buttons. */
public final class MouseState {
   private MouseState() {
   }

   /** SDL counts from one and swaps middle and right. */
   public static int fromSdl(int sdlButton) {
      return sdlButton == 3 ? 1 : sdlButton == 2 ? 2 : sdlButton - 1;
   }

   public static int toSdl(int button) {
      return button == 1 ? 3 : button == 2 ? 2 : button + 1;
   }

   public static boolean isDown(int button) {
      int sdlButton = toSdl(button);
      return (SDLMouse.SDL_GetMouseState((FloatBuffer)null, (FloatBuffer)null) & 1 << sdlButton - 1) != 0;
   }
}
