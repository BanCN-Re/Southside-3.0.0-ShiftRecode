package dev.southside.utils;

import dev.southside.utils.player.MouseState;
import dev.southside.patch.McAccess;
import dev.southside.utils.MousePositionHelper.Inner;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;

public class MousePlatformImpl implements IMousePlatform {
   private double lastScrollValue;

   @Override
   public double getCurrentValue() {
      return Inner.getX();
   }

   @Override
   public double getCurrentValueEx() {
      return Inner.getY();
   }

   @Override
   public double getCurrentValueAlt() {
      ScrollWheelHandler scroller = McAccess.getObject(MouseHandler.class, MinecraftAccess.getMc().mouseHandler, "scrollWheelHandler");
      double cumulVertical = McAccess.getDouble(ScrollWheelHandler.class, scroller, "accumulatedScrollY");
      double d = cumulVertical - this.lastScrollValue;
      this.lastScrollValue = cumulVertical;
      return d;
   }

   @Override
   public double getCursorDeltaX() {
      return McAccess.getDouble(MouseHandler.class, MinecraftAccess.getMc().mouseHandler, "accumulatedDX");
   }

   @Override
   public double getCursorDeltaY() {
      return McAccess.getDouble(MouseHandler.class, MinecraftAccess.getMc().mouseHandler, "accumulatedDY");
   }

   @Override
   public int computeInt(int n) {
      return MouseState.isDown(n) ? 1 : 0;
   }

   @Override
   public boolean isKeyDown(int n) {
      return MouseState.isDown(n);
   }
}
