package dev.southside.utils;

import dev.southside.utils.player.MouseState;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.southside.event.EventTarget;
import dev.southside.event.events.ButtonEvent;
import dev.southside.event.events.KeyCodeEvent;
import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class KeyBindHandler {
   public static final KeyBindHandler INSTANCE = new KeyBindHandler();
   private final ConcurrentHashMap<KeyBindHandler.Inner, OneKeyBind> keyBinds = new ConcurrentHashMap<>();

   public static boolean isValid(KeyMapping keyBinding) {
      Key key = InputConstants.getKey(keyBinding.saveString());
      int code = key.getValue();
      if (key.getType() == Type.MOUSE) {
         return code >= 1 && code <= 8 && MouseState.isDown(MouseState.fromSdl(code));
      } else {
         return key.getType() != Type.KEYBOARD ? keyBinding.isDown() : code > 0 && InputConstants.isKeyDown(code);
      }
   }

   public void performAction(Field field, Object obj, OneKeyBind oneKeyBind) {
      this.keyBinds.put(new KeyBindHandler.Inner(field, obj), oneKeyBind);
   }

   @EventTarget
   public void onButton(ButtonEvent buttonEvent) {
      if (buttonEvent.getAction() == 1) {
         this.performActionEx();
      }
   }

   public void performAction() {
      for (KeyBindHandler.Inner inner : this.keyBinds.keySet()) {
         if (inner.owner != null) {
            try {
               this.keyBinds.put(inner, (OneKeyBind)inner.field.get(inner.owner));
            } catch (IllegalAccessException e) {
            }
         }
      }
   }

   public void clear() {
      this.keyBinds.clear();
   }

   @EventTarget
   public void onKeyCode(KeyCodeEvent keyCodeEvent) {
      this.performActionEx();
   }

   private void performActionEx() {
      for (OneKeyBind oneKeyBind : this.keyBinds.values()) {
         if (oneKeyBind.isValid()) {
            oneKeyBind.performAction();
         }
      }
   }

   private static final class Inner {
      public final Field field;
      public final Object owner;

      public Inner(Field field2, Object obj) {
         this.field = field2;
         this.owner = obj;
      }
   }
}
