package dev.southside.mixin.accessors;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.southside.render.MenuSceneRenderer;
import dev.southside.utils.CustomMenuController;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class IMouse {
   @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
   private boolean menuClick(Screen screen, MouseButtonEvent event, boolean doubleClick, Operation<Boolean> operation) {
      if (!CustomMenuController.isCustomScreen(screen)) {
         return (Boolean)operation.call(new Object[]{screen, event, doubleClick});
      }

      double d = event.x();
      double d2 = event.y();
      int n = event.button();
      CustomMenuController.Entry entryExEx = CustomMenuController.getEntryExEx(screen);
      return !entryExEx.isValid(d, d2)
         ? CustomMenuController.isValid(screen, d, d2, n)
         : CustomMenuController.getMenuScreenLayout(screen).isValid(entryExEx.computeDouble(d), entryExEx.computeDoubleEx(d2), n);
   }

   @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
   private boolean menuRelease(Screen screen, MouseButtonEvent event, Operation<Boolean> operation) {
      if (!CustomMenuController.isCustomScreen(screen)) {
         return (Boolean)operation.call(new Object[]{screen, event});
      }

      double d = event.x();
      double d2 = event.y();
      int n = event.button();
      if (MenuSceneRenderer.INSTANCE.isKeyDown(n)) {
         return true;
      }

      CustomMenuController.Entry entryExEx = CustomMenuController.getEntryExEx(screen);
      return CustomMenuController.getMenuScreenLayout(screen).isValidEx(entryExEx.computeDouble(d), entryExEx.computeDoubleEx(d2), n);
   }

   @WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
   private boolean menuScroll(Screen screen, double d, double d2, double d3, double d4, Operation<Boolean> operation) {
      if (!CustomMenuController.isCustomScreen(screen)) {
         return (Boolean)operation.call(new Object[]{screen, d, d2, d3, d4});
      }

      CustomMenuController.Entry entryExEx = CustomMenuController.getEntryExEx(screen);
      return !entryExEx.isValid(d, d2) ? false : CustomMenuController.getMenuScreenLayout(screen).isValid(d4);
   }

   @WrapOperation(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseMoved(DD)V"))
   private void menuMove(Screen screen, double d, double d2, Operation<Void> operation) {
      if (!CustomMenuController.isCustomScreen(screen)) {
         operation.call(new Object[]{screen, d, d2});
      }
   }

   @WrapOperation(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"))
   private boolean menuDrag(Screen screen, MouseButtonEvent event, double d3, double d4, Operation<Boolean> operation) {
      if (!CustomMenuController.isCustomScreen(screen)) {
         return (Boolean)operation.call(new Object[]{screen, event, d3, d4});
      }

      double d = event.x();
      double d2 = event.y();
      int n = event.button();
      if (MenuSceneRenderer.INSTANCE.isValid(d3, d4)) {
         return true;
      }

      CustomMenuController.Entry entryExEx = CustomMenuController.getEntryExEx(screen);
      return CustomMenuController.getMenuScreenLayout(screen)
         .isHovered(entryExEx.computeDouble(d), entryExEx.computeDoubleEx(d2), n, d3 / entryExEx.getScale(), d4 / entryExEx.getScale());
   }
}
