package dev.southside.patch;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.system.MemoryStack;
import sun.misc.Unsafe;

/**
 * Zero-AccessTransformer, zero-Mixin-Accessor reflection & Unsafe bridge.
 * Uses sun.misc.Unsafe for direct private/final field access and
 * MethodHandles.Lookup.IMPL_LOOKUP for fast private/protected method invocation.
 */
@SuppressWarnings("removal")
public final class McAccess {
   private static final Unsafe UNSAFE;
   private static final MethodHandles.Lookup IMPL_LOOKUP;

   private static final Map<String, Long> INSTANCE_FIELD_OFFSETS = new ConcurrentHashMap<>();
   private static final Map<String, StaticFieldSlot> STATIC_FIELDS = new ConcurrentHashMap<>();
   private static final Map<String, MethodHandle> METHOD_HANDLES = new ConcurrentHashMap<>();

   private record StaticFieldSlot(Object base, long offset) {}

   static {
      Unsafe u;
      MethodHandles.Lookup lookup;
      try {
         Field f = Unsafe.class.getDeclaredField("theUnsafe");
         f.setAccessible(true);
         u = (Unsafe) f.get(null);
      } catch (Throwable t) {
         throw new ExceptionInInitializerError(t);
      }
      try {
         Field lf = MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
         lookup = (MethodHandles.Lookup) u.getObject(u.staticFieldBase(lf), u.staticFieldOffset(lf));
      } catch (Throwable t) {
         lookup = MethodHandles.lookup();
      }
      UNSAFE = u;
      IMPL_LOOKUP = lookup;
   }

   private McAccess() {
   }

   public static Unsafe unsafe() {
      return UNSAFE;
   }

   public static MethodHandles.Lookup implLookup() {
      return IMPL_LOOKUP;
   }

   public static Field findField(Class<?> owner, String name) {
      Class<?> cur = owner;
      while (cur != null) {
         try {
            return cur.getDeclaredField(name);
         } catch (NoSuchFieldException ignored) {
            cur = cur.getSuperclass();
         }
      }
      throw new RuntimeException("Field not found: " + owner.getName() + "." + name);
   }

   public static long fieldOffset(Class<?> owner, String name) {
      String key = owner.getName() + "#" + name;
      return INSTANCE_FIELD_OFFSETS.computeIfAbsent(key, k -> {
         Field f = findField(owner, name);
         return UNSAFE.objectFieldOffset(f);
      });
   }

   private static StaticFieldSlot staticSlot(Class<?> owner, String name) {
      String key = owner.getName() + "#" + name;
      return STATIC_FIELDS.computeIfAbsent(key, k -> {
         Field f = findField(owner, name);
         return new StaticFieldSlot(UNSAFE.staticFieldBase(f), UNSAFE.staticFieldOffset(f));
      });
   }

   public static Method findMethod(Class<?> owner, String name, Class<?>... params) {
      Class<?> cur = owner;
      while (cur != null) {
         try {
            return cur.getDeclaredMethod(name, params);
         } catch (NoSuchMethodException ignored) {
            cur = cur.getSuperclass();
         }
      }
      // Fallback: check interfaces
      for (Class<?> iface : owner.getInterfaces()) {
         try {
            return iface.getMethod(name, params);
         } catch (NoSuchMethodException ignored) {
         }
      }
      throw new RuntimeException("Method not found: " + owner.getName() + "." + name);
   }

   public static MethodHandle methodHandle(Class<?> owner, String name, Class<?>... params) {
      StringBuilder sb = new StringBuilder(owner.getName()).append('#').append(name).append('(');
      for (Class<?> p : params) {
         sb.append(p.getName()).append(',');
      }
      sb.append(')');
      return METHOD_HANDLES.computeIfAbsent(sb.toString(), k -> {
         try {
            Method m = findMethod(owner, name, params);
            return IMPL_LOOKUP.unreflect(m);
         } catch (IllegalAccessException e) {
            throw new RuntimeException("Failed to unreflect " + k, e);
         }
      });
   }

   public static MethodHandle findByNameAndArity(Class<?> owner, String name, int paramCount) {
      String key = owner.getName() + "#" + name + "/" + paramCount;
      return METHOD_HANDLES.computeIfAbsent(key, k -> {
         Class<?> cur = owner;
         while (cur != null) {
            for (Method m : cur.getDeclaredMethods()) {
               if (m.getName().equals(name) && m.getParameterCount() == paramCount) {
                  try {
                     return IMPL_LOOKUP.unreflect(m);
                  } catch (IllegalAccessException e) {
                     throw new RuntimeException("Failed to unreflect " + k, e);
                  }
               }
            }
            cur = cur.getSuperclass();
         }
         throw new RuntimeException("Method not found: " + key);
      });
   }

   // ---- Instance field accessors (work on private & final fields) ----

   @SuppressWarnings("unchecked")
   public static <T> T getObject(Object target, String field) {
      return (T) UNSAFE.getObject(target, fieldOffset(target.getClass(), field));
   }

   @SuppressWarnings("unchecked")
   public static <T> T getObject(Class<?> owner, Object target, String field) {
      return (T) UNSAFE.getObject(target, fieldOffset(owner, field));
   }

   public static void setObject(Object target, String field, Object value) {
      UNSAFE.putObject(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setObject(Class<?> owner, Object target, String field, Object value) {
      UNSAFE.putObject(target, fieldOffset(owner, field), value);
   }

   public static int getInt(Object target, String field) {
      return UNSAFE.getInt(target, fieldOffset(target.getClass(), field));
   }

   public static int getInt(Class<?> owner, Object target, String field) {
      return UNSAFE.getInt(target, fieldOffset(owner, field));
   }

   public static void setInt(Object target, String field, int value) {
      UNSAFE.putInt(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setInt(Class<?> owner, Object target, String field, int value) {
      UNSAFE.putInt(target, fieldOffset(owner, field), value);
   }

   public static long getLong(Object target, String field) {
      return UNSAFE.getLong(target, fieldOffset(target.getClass(), field));
   }

   public static long getLong(Class<?> owner, Object target, String field) {
      return UNSAFE.getLong(target, fieldOffset(owner, field));
   }

   public static void setLong(Object target, String field, long value) {
      UNSAFE.putLong(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setLong(Class<?> owner, Object target, String field, long value) {
      UNSAFE.putLong(target, fieldOffset(owner, field), value);
   }

   public static float getFloat(Object target, String field) {
      return UNSAFE.getFloat(target, fieldOffset(target.getClass(), field));
   }

   public static float getFloat(Class<?> owner, Object target, String field) {
      return UNSAFE.getFloat(target, fieldOffset(owner, field));
   }

   public static void setFloat(Object target, String field, float value) {
      UNSAFE.putFloat(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setFloat(Class<?> owner, Object target, String field, float value) {
      UNSAFE.putFloat(target, fieldOffset(owner, field), value);
   }

   public static double getDouble(Object target, String field) {
      return UNSAFE.getDouble(target, fieldOffset(target.getClass(), field));
   }

   public static double getDouble(Class<?> owner, Object target, String field) {
      return UNSAFE.getDouble(target, fieldOffset(owner, field));
   }

   public static void setDouble(Object target, String field, double value) {
      UNSAFE.putDouble(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setDouble(Class<?> owner, Object target, String field, double value) {
      UNSAFE.putDouble(target, fieldOffset(owner, field), value);
   }

   public static boolean getBoolean(Object target, String field) {
      return UNSAFE.getBoolean(target, fieldOffset(target.getClass(), field));
   }

   public static boolean getBoolean(Class<?> owner, Object target, String field) {
      return UNSAFE.getBoolean(target, fieldOffset(owner, field));
   }

   public static void setBoolean(Object target, String field, boolean value) {
      UNSAFE.putBoolean(target, fieldOffset(target.getClass(), field), value);
   }

   public static void setBoolean(Class<?> owner, Object target, String field, boolean value) {
      UNSAFE.putBoolean(target, fieldOffset(owner, field), value);
   }

   // ---- Static field accessors ----

   @SuppressWarnings("unchecked")
   public static <T> T getStaticObject(Class<?> owner, String field) {
      StaticFieldSlot slot = staticSlot(owner, field);
      return (T) UNSAFE.getObject(slot.base, slot.offset);
   }

   public static void setStaticObject(Class<?> owner, String field, Object value) {
      StaticFieldSlot slot = staticSlot(owner, field);
      UNSAFE.putObject(slot.base, slot.offset, value);
   }

   public static void setStaticInt(Class<?> owner, String field, int value) {
      StaticFieldSlot slot = staticSlot(owner, field);
      UNSAFE.putInt(slot.base, slot.offset, value);
   }

   // ---- Method invocation helpers ----

   @SuppressWarnings("unchecked")
   public static <T> T invoke(Class<?> owner, Object target, String name, Class<?>[] paramTypes, Object... args) {
      try {
         MethodHandle mh = methodHandle(owner, name, paramTypes);
         if (target == null) {
            return (T) mh.invokeWithArguments(args);
         }
         Object[] full = new Object[args.length + 1];
         full[0] = target;
         System.arraycopy(args, 0, full, 1, args.length);
         return (T) mh.invokeWithArguments(full);
      } catch (Throwable t) {
         if (t instanceof RuntimeException re) throw re;
         if (t instanceof Error err) throw err;
         throw new RuntimeException("Invoke failed: " + owner.getName() + "." + name, t);
      }
   }

   @SuppressWarnings("unchecked")
   public static <T> T invoke0(Object target, String name) {
      return invoke(target.getClass(), target, name, new Class<?>[0]);
   }

   @SuppressWarnings("unchecked")
   public static <T> T invoke0(Class<?> owner, Object target, String name) {
      return invoke(owner, target, name, new Class<?>[0]);
   }

   @SuppressWarnings("unchecked")
   public static <T> T invokeStatic(Class<?> owner, String name, Class<?>[] paramTypes, Object... args) {
      return invoke(owner, null, name, paramTypes, args);
   }

   @SuppressWarnings("unchecked")
   public static <T> T invokeArity(Class<?> owner, Object target, String name, Object... args) {
      try {
         MethodHandle mh = findByNameAndArity(owner, name, args.length);
         if (target == null) {
            return (T) mh.invokeWithArguments(args);
         }
         Object[] full = new Object[args.length + 1];
         full[0] = target;
         System.arraycopy(args, 0, full, 1, args.length);
         return (T) mh.invokeWithArguments(full);
      } catch (Throwable t) {
         if (t instanceof RuntimeException re) throw re;
         if (t instanceof Error err) throw err;
         throw new RuntimeException("InvokeArity failed: " + owner.getName() + "." + name, t);
      }
   }

   // ---- Specialized domain helpers replacing duck-interface Mixins ----

   public static void setVec3(Vec3 vec, double x, double y, double z) {
      setDouble(Vec3.class, vec, "x", x);
      setDouble(Vec3.class, vec, "y", y);
      setDouble(Vec3.class, vec, "z", z);
   }

   public static void flushGui() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.gameRenderer == null) {
         return;
      }
      GuiRenderer guiRenderer = getObject(GameRenderer.class, mc.gameRenderer, "guiRenderer");
      GuiRenderState guiRenderState = getObject(GameRenderer.class, mc.gameRenderer, "guiRenderState");
      FogRenderer fogRenderer = getObject(GameRenderer.class, mc.gameRenderer, "fogRenderer");
      if (guiRenderer != null && guiRenderState != null && fogRenderer != null) {
         guiRenderer.render(fogRenderer.getBuffer(FogRenderer.FogMode.NONE));
         guiRenderState.reset();
      }
   }

   public static GpuBufferSlice getNoFogBuffer() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.gameRenderer == null) {
         return null;
      }
      FogRenderer fogRenderer = getObject(GameRenderer.class, mc.gameRenderer, "fogRenderer");
      return fogRenderer != null ? fogRenderer.getBuffer(FogRenderer.FogMode.NONE) : null;
   }

   public static void setPostPassBlurConfig(PostPass pass, float blurDirX, float blurDirY, float radius, float radiusMultiplier, float sampleRate) {
      String name = getObject(PostPass.class, pass, "name");
      Map<String, GpuBuffer> customUniforms = getObject(PostPass.class, pass, "customUniforms");
      int size = new Std140SizeCalculator().putVec2().putFloat().putFloat().putFloat().get();
      try (MemoryStack stack = MemoryStack.stackPush()) {
         Std140Builder builder = Std140Builder.onStack(stack, size);
         builder.putVec2(blurDirX, blurDirY);
         builder.putFloat(radius);
         builder.putFloat(radiusMultiplier);
         builder.putFloat(sampleRate);
         GpuBuffer old = customUniforms.put(
            "BlurConfig",
            RenderSystem.getDevice().createBuffer(() -> name + " / BlurConfig", 128, builder.get())
         );
         if (old != null) {
            old.close();
         }
      }
   }

   public static void ensureMainTargetStencil() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) return;
      RenderTarget target = mc.getMainRenderTarget();
      if (target != null && !target.useStencil) {
         setBoolean(RenderTarget.class, target, "useStencil", true);
         target.resize(target.width, target.height);
      }
   }

   // ---- Typed AT-replacement helpers (zero AccessTransformer needed) ----

   public static int getSelectedSlot(Inventory inv) {
      return getInt(Inventory.class, inv, "selected");
   }

   public static void setSelectedSlot(Inventory inv, int slot) {
      setInt(Inventory.class, inv, "selected", slot);
   }

   public static NonNullList<ItemStack> getInventoryItems(Inventory inv) {
      return getObject(Inventory.class, inv, "items");
   }

   public static Entity getCameraEntity(Minecraft mc) {
      return getObject(Minecraft.class, mc, "cameraEntity");
   }

   public static int getRightClickDelay(Minecraft mc) {
      return getInt(Minecraft.class, mc, "rightClickDelay");
   }

   public static void setRightClickDelay(Minecraft mc, int val) {
      setInt(Minecraft.class, mc, "rightClickDelay", val);
   }

   public static int getMissTime(Minecraft mc) {
      return getInt(Minecraft.class, mc, "missTime");
   }

   public static void setMissTime(Minecraft mc, int val) {
      setInt(Minecraft.class, mc, "missTime", val);
   }

   public static void startUseItem(Minecraft mc) {
      invoke0(Minecraft.class, mc, "startUseItem");
   }

   public static double getMoveX(ServerboundMovePlayerPacket p) {
      return getDouble(ServerboundMovePlayerPacket.class, p, "x");
   }

   public static void setMoveX(ServerboundMovePlayerPacket p, double v) {
      setDouble(ServerboundMovePlayerPacket.class, p, "x", v);
   }

   public static double getMoveY(ServerboundMovePlayerPacket p) {
      return getDouble(ServerboundMovePlayerPacket.class, p, "y");
   }

   public static void setMoveY(ServerboundMovePlayerPacket p, double v) {
      setDouble(ServerboundMovePlayerPacket.class, p, "y", v);
   }

   public static double getMoveZ(ServerboundMovePlayerPacket p) {
      return getDouble(ServerboundMovePlayerPacket.class, p, "z");
   }

   public static void setMoveZ(ServerboundMovePlayerPacket p, double v) {
      setDouble(ServerboundMovePlayerPacket.class, p, "z", v);
   }

   public static float getMoveYRot(ServerboundMovePlayerPacket p) {
      return getFloat(ServerboundMovePlayerPacket.class, p, "yRot");
   }

   public static void setMoveYRot(ServerboundMovePlayerPacket p, float v) {
      setFloat(ServerboundMovePlayerPacket.class, p, "yRot", v);
   }

   public static float getMoveXRot(ServerboundMovePlayerPacket p) {
      return getFloat(ServerboundMovePlayerPacket.class, p, "xRot");
   }

   public static void setMoveXRot(ServerboundMovePlayerPacket p, float v) {
      setFloat(ServerboundMovePlayerPacket.class, p, "xRot", v);
   }

   public static boolean hasMoveRot(ServerboundMovePlayerPacket p) {
      return getBoolean(ServerboundMovePlayerPacket.class, p, "hasRot");
   }

   public static boolean getWasSprinting(LocalPlayer p) {
      return getBoolean(LocalPlayer.class, p, "wasSprinting");
   }

   public static void setWasSprinting(LocalPlayer p, boolean v) {
      setBoolean(LocalPlayer.class, p, "wasSprinting", v);
   }

   public static int getPositionReminder(LocalPlayer p) {
      return getInt(LocalPlayer.class, p, "positionReminder");
   }

   public static void setPositionReminder(LocalPlayer p, int v) {
      setInt(LocalPlayer.class, p, "positionReminder", v);
   }

   public static boolean getStartedUsingItem(LocalPlayer p) {
      return getBoolean(LocalPlayer.class, p, "startedUsingItem");
   }

   public static void setStartedUsingItem(LocalPlayer p, boolean v) {
      setBoolean(LocalPlayer.class, p, "startedUsingItem", v);
   }

   public static void ensureHasSentCarriedItem(MultiPlayerGameMode gm) {
      invoke0(MultiPlayerGameMode.class, gm, "ensureHasSentCarriedItem");
   }

   public static void startPrediction(MultiPlayerGameMode gm, ClientLevel level, PredictiveAction action) {
      invoke(MultiPlayerGameMode.class, gm, "startPrediction", new Class<?>[]{ClientLevel.class, PredictiveAction.class}, level, action);
   }

   public static int getCarriedIndex(MultiPlayerGameMode gm) {
      return getInt(MultiPlayerGameMode.class, gm, "carriedIndex");
   }

   public static void setCarriedIndex(MultiPlayerGameMode gm, int idx) {
      setInt(MultiPlayerGameMode.class, gm, "carriedIndex", idx);
   }

   public static ClientPacketListener getGameModeConnection(MultiPlayerGameMode gm) {
      return getObject(MultiPlayerGameMode.class, gm, "connection");
   }

   public static int getInteractEntityId(ServerboundInteractPacket p) {
      return getInt(ServerboundInteractPacket.class, p, "entityId");
   }

   public static boolean isAttackInteractPacket(ServerboundInteractPacket p) {
      Object action = getObject(ServerboundInteractPacket.class, p, "action");
      Object attackAction = getStaticObject(ServerboundInteractPacket.class, "ATTACK_ACTION");
      return action != null && action == attackAction;
   }

   public static boolean isArrowInGround(AbstractArrow arrow) {
      return invoke0(AbstractArrow.class, arrow, "isInGround");
   }

   public static EntityDimensions getEntityDimensions(Entity e) {
      return getObject(Entity.class, e, "dimensions");
   }

   public static Vec2 getMoveVector(ClientInput input) {
      return getObject(ClientInput.class, input, "moveVector");
   }

   public static void setMoveVector(ClientInput input, Vec2 v) {
      setObject(ClientInput.class, input, "moveVector", v);
   }

   public static int getNoJumpDelay(LivingEntity e) {
      return getInt(LivingEntity.class, e, "noJumpDelay");
   }

   public static void setNoJumpDelay(LivingEntity e, int v) {
      setInt(LivingEntity.class, e, "noJumpDelay", v);
   }

   public static float getCrossbowShootingPower(ChargedProjectiles projectiles) {
      return invokeStatic(CrossbowItem.class, "getShootingPower", new Class<?>[]{ChargedProjectiles.class}, projectiles);
   }

   public static boolean getTickDayTime(ClientLevel level) {
      return getBoolean(ClientLevel.class, level, "tickDayTime");
   }

   public static void setTickDayTime(ClientLevel level, boolean v) {
      setBoolean(ClientLevel.class, level, "tickDayTime", v);
   }

   public static OptionInstance<Boolean> getToggleSprint(Options opts) {
      return getObject(Options.class, opts, "toggleSprint");
   }

   public static PlayerInfo getPlayerInfo(AbstractClientPlayer p) {
      return invoke0(AbstractClientPlayer.class, p, "getPlayerInfo");
   }
}
