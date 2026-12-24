package dev.southside.patch;

import com.google.common.collect.MapMaker;
import dev.southside.utils.IImeTextTarget;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class StateStore {
   private StateStore() {
   }

   public static final AtomicBoolean mcScreenCloseFlag = new AtomicBoolean(false);
   public static final AtomicBoolean mcTickObserved = new AtomicBoolean(false);
   public static final AtomicInteger mcInitialTickCount = new AtomicInteger(0);

   public static volatile Matrix4f worldRenderMatrix;
   public static volatile Matrix4f worldProjectionMatrix;
   public static volatile Frustum levelRendererFrustum;
   public static volatile float timerSpeed = 1.0F;

   public static float cameraX;
   public static float cameraY;
   public static float cameraZ;
   public static boolean cameraPosOverridden;

   public static boolean entityRenderOutlineActive;

   public static boolean skipAttackSync;
   public static boolean keyboardInputSlowdownBypassed;
   public static float inGameHudHotbarAnim;
   public static int heldItemRendererMode;
   public static int commandSuggestionsState;
   public static boolean clientPacketSuppressMove;

   // Weak identity maps: Entity.hashCode throws until an entity has been given its id.
   private static final Map<EntityRenderState, Entity> RENDER_STATE_ENTITY =
      new MapMaker().weakKeys().makeMap();

   public static void setRenderStateEntity(EntityRenderState state, Entity entity) {
      if (state != null) {
         if (entity == null) {
            RENDER_STATE_ENTITY.remove(state);
         } else {
            RENDER_STATE_ENTITY.put(state, entity);
         }
      }
   }

   public static Entity getRenderStateEntity(EntityRenderState state) {
      return state == null ? null : RENDER_STATE_ENTITY.get(state);
   }

   private static final Map<Object, Map<String, Object>> GENERIC_STATES =
      new MapMaker().weakKeys().makeMap();

   public static Map<String, Object> bag(Object instance) {
      return GENERIC_STATES.computeIfAbsent(instance, k -> new java.util.concurrent.ConcurrentHashMap<>());
   }

   @SuppressWarnings("unchecked")
   public static <T> T get(Object instance, String key, T defaultValue) {
      Map<String, Object> m = GENERIC_STATES.get(instance);
      if (m == null) return defaultValue;
      Object v = m.get(key);
      return v == null ? defaultValue : (T) v;
   }

   public static void put(Object instance, String key, Object value) {
      if (instance == null) return;
      if (value == null) {
         Map<String, Object> m = GENERIC_STATES.get(instance);
         if (m != null) m.remove(key);
      } else {
         bag(instance).put(key, value);
      }
   }

   public static final class RemoteInterpState {
      public int lerpSteps;
      public double lerpX;
      public double lerpY;
      public double lerpZ;
      public double lerpYRot;
      public double lerpXRot;
      public double lerpHeadYRot;
      public int headLerpSteps;
      public Vec3 lastServerPos;
   }

   private static final Map<Object, RemoteInterpState> REMOTE_INTERP =
      new MapMaker().weakKeys().makeMap();

   public static RemoteInterpState remoteInterp(Object entity) {
      return REMOTE_INTERP.computeIfAbsent(entity, k -> new RemoteInterpState());
   }

   private static final Map<Object, IImeTextTarget> IME_TARGETS =
      new MapMaker().weakKeys().makeMap();

   public static IImeTextTarget imeTarget(Object widgetOrScreen) {
      if (widgetOrScreen == null) return null;
      if (widgetOrScreen instanceof IImeTextTarget already) {
         return already;
      }
      return IME_TARGETS.computeIfAbsent(widgetOrScreen, obj -> text -> {
         if (text == null || text.isEmpty()) return;
         if (obj instanceof EditBox editBox) {
            boolean editable = McAccess.getBoolean(EditBox.class, editBox, "isEditable");
            if (editable && editBox.isFocused()) {
               editBox.insertText(text);
            }
         } else if (obj instanceof MultiLineEditBox mlBox) {
            if (mlBox.isFocused()) {
               Object textField = McAccess.getObject(MultiLineEditBox.class, mlBox, "textField");
               if (textField != null) {
                  McAccess.invoke(textField.getClass(), textField, "insertText", new Class<?>[]{String.class}, text);
               }
            }
         } else if (obj instanceof BookEditScreen bookScreen) {
            MultiLineEditBox page = McAccess.getObject(BookEditScreen.class, bookScreen, "page");
            if (page != null) {
               imeTarget(page).commitText(text);
            }
         }
      });
   }
}
