package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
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
import org.lwjgl.glfw.GLFW;

public class KeyBindHandler {
   public static final KeyBindHandler INSTANCE = new KeyBindHandler();
   @SerializedName("keyBinds")
   private final ConcurrentHashMap<KeyBindHandler.Inner, OneKeyBind> keyBinds = new ConcurrentHashMap<>();

   public static boolean isValid(KeyMapping keyBinding) {
      Key key = InputConstants.getKey(keyBinding.saveString());
      long handle = Minecraft.getInstance().getWindow().getWindow();
      int code = key.getValue();
      if (key.getType() == Type.MOUSE) {
         return code >= 0 && code <= 7 && GLFW.glfwGetMouseButton(handle, code) == 1;
      } else {
         return key.getType() != Type.KEYSYM ? keyBinding.isDown() : code >= 32 && code <= 348 && GLFW.glfwGetKey(handle, code) == 1;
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
      @SerializedName("field")
      public final Field field;
      @SerializedName("owner")
      public final Object owner;

      public Inner(Field field2, Object obj) {
         this.field = field2;
         this.owner = obj;
      }
   }
}
