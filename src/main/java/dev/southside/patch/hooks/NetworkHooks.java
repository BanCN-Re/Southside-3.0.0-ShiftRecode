package dev.southside.patch.hooks;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.southside.Southside;
import dev.southside.event.EventBus;
import dev.southside.event.Stage;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.ConnectionEvent;
import dev.southside.event.events.CustomPayloadEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.event.events.EntityEvent;
import dev.southside.event.events.MessageEvent;
import dev.southside.event.events.ServerJoinEvent;
import dev.southside.event.events.WorldJoinEvent;
import dev.southside.module.impl.misc.AntiNick;
import dev.southside.module.impl.misc.ChatBypass;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.module.impl.movement.TP2Bed;
import dev.southside.patch.McAccess;
import dev.southside.patch.StateStore;
import dev.southside.utils.BlinkUtils;
import dev.southside.utils.CustomPayloadHelper;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.IText;
import dev.southside.utils.InteractionStateFlags;
import dev.southside.utils.IslandVisitorEntity;
import dev.southside.utils.MovementFreezeManager;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.NetworkReadyEvent;
import dev.southside.utils.PacketDispatchHook;
import dev.southside.utils.PacketSentEvent;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.PingSpoofManager;
import dev.southside.utils.Rotation;
import dev.southside.utils.RotationManager;
import dev.southside.utils.ServerPacketManager;
import dev.southside.utils.heypixel.HeypixelViaversionItemTransfer;
import dev.southside.utils.network.ProtectionUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.Identifier;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class NetworkHooks {
   private static float savedClientYaw;
   private static float savedClientPitch;
   private static boolean restoreClientRotation;
   private static boolean worldAlreadyLoaded;
   private static float savedInteractYaw;
   private static float savedInteractPitch;

   private NetworkHooks() {
   }

   private static boolean ready() {
      return Southside.isRuntimeReady();
   }

   // ---- Connection hooks ----

   private static boolean shouldCancelConnectionPacket(Connection conn, Packet<?> packet, TransferOrigin origin) {
      if (!ready()) return false;
      EventBus eventBus = Southside.INSTANCE.getEventBus();
      PacketListener listener = McAccess.getObject(Connection.class, conn, "packetListener");
      if (listener == null) {
         listener = McAccess.getObject(Connection.class, conn, "disconnectListener");
      }
      ConnectionEvent event = new ConnectionEvent(conn, listener, packet, origin);
      return eventBus.postCancellable(event).isCancelled();
   }

   public static boolean beforePacketSend(Connection conn, Packet<?> packet) {
      return shouldCancelConnectionPacket(conn, packet, TransferOrigin.SEND);
   }

   public static ChannelFuture observeFlushedWrite(Connection conn, Channel channel, Object obj) {
      ChannelFuture future = channel.writeAndFlush(obj);
      if (obj instanceof Packet<?> pkt) {
         PacketDispatchHook.performAction(conn, pkt, future);
      }
      return future;
   }

   public static ChannelFuture observeWrite(Connection conn, Channel channel, Object obj) {
      ChannelFuture future = channel.write(obj);
      if (obj instanceof Packet<?> pkt) {
         PacketDispatchHook.performAction(conn, pkt, future);
      }
      return future;
   }

   public static void connectionSend(Connection conn, Packet<?> packet) {
      if (!ready()) {
         conn.send(packet, null);
         return;
      }
      DirectionEvent event = new DirectionEvent(TransferOrigin.SEND, packet, conn);
      PacketUtils.trackMovementPacket(event.getPacket());
      if (!Southside.INSTANCE.getEventBus().postCancellable(event).isCancelled()) {
         if (BlinkUtils.handleOutgoingPacket(event.getPacket())) {
            conn.send(event.getPacket(), null);
            Southside.INSTANCE.getEventBus().dispatch(new PacketSentEvent(event.getPacket()));
         }
      }
   }

   @SuppressWarnings("unchecked")
   private static void invokeGenericsFtw(Packet<?> packet, PacketListener listener) {
      McAccess.invoke(Connection.class, null, "genericsFtw", new Class<?>[]{Packet.class, PacketListener.class}, packet, listener);
   }

   public static void connectionChannelRead0(Connection conn, ChannelHandlerContext ctx, Packet<?> packet) {
      if (shouldCancelConnectionPacket(conn, packet, TransferOrigin.RECEIVE)) {
         return;
      }
      Channel channel = McAccess.getObject(Connection.class, conn, "channel");
      if (channel == null || !channel.isOpen()) {
         return;
      }
      PacketListener listener = McAccess.getObject(Connection.class, conn, "packetListener");
      if (listener == null) {
         throw new IllegalStateException("Received a packet before the packet listener was initialized");
      }
      if (!(packet instanceof ClientboundBundlePacket bundle)) {
         Packet<?> pkt2 = ready() ? HeypixelViaversionItemTransfer.transferStack(packet) : packet;
         if (prepareIncomingPacket(conn, pkt2) && listener.shouldHandleMessage(pkt2)) {
            try {
               invokeGenericsFtw(pkt2, listener);
            } catch (RunningOnDifferentThreadException ignored) {
            } catch (RejectedExecutionException e2) {
               conn.disconnect(Component.translatable("multiplayer.disconnect.server_shutdown"));
            } catch (ClassCastException e3) {
               Logger logger = McAccess.getStaticObject(Connection.class, "LOGGER");
               if (logger != null) logger.error("Received {} that couldn't be processed", pkt2.getClass(), e3);
               conn.disconnect(Component.translatable("multiplayer.disconnect.invalid_packet"));
            }
            int received = McAccess.getInt(Connection.class, conn, "receivedPackets");
            McAccess.setInt(Connection.class, conn, "receivedPackets", received + 1);
         }
      } else {
         for (Packet<?> sub : bundle.subPackets()) {
            Packet<?> pkt2 = ready() ? HeypixelViaversionItemTransfer.transferStack(sub) : sub;
            if (prepareIncomingPacket(conn, pkt2)) {
               try {
                  invokeGenericsFtw(pkt2, listener);
               } catch (RunningOnDifferentThreadException ignored) {
               }
            }
         }
      }
   }

   private static boolean prepareIncomingPacket(Connection conn, Packet<?> packet) {
      if (!ready()) return true;
      updateSprintState(packet);
      if (PingSpoofManager.shouldHandlePacket(packet)) {
         return false;
      }
      if (Disabler.isValidEx() && Disabler.isValidAlt()) {
         Minecraft.getInstance().execute(() -> Disabler.postDelayPackets(packet));
         return false;
      }
      if (packet instanceof ClientboundSystemChatPacket chatPkt && chatPkt.content().getString().contains("Veta")) {
         Southside.INSTANCE.setInitialized(true);
      }
      DirectionEvent event = new DirectionEvent(TransferOrigin.RECEIVE, packet, conn);
      if (!Southside.INSTANCE.getEventBus().postCancellable(event).isCancelled() && !ServerPacketManager.shouldHandlePacket(packet)) {
         MovementFreezeManager.handlePacket(packet);
         return true;
      }
      return false;
   }

   private static void updateSprintState(Packet<?> packet) {
      if (packet instanceof ClientboundSetEntityDataPacket dataPkt) {
         int id = dataPkt.id();
         List<DataValue<?>> list = dataPkt.packedItems();
         if (IMinecraft.mc.player != null && id == IMinecraft.mc.player.getId()) {
            for (DataValue<?> entry : list) {
               if (entry.id() == 0 && entry.value() instanceof Byte val) {
                  MovementUtils.active = (val & 8) != 0;
               }
            }
         }
      }
   }

   // ---- ClientPacketListener hooks ----

   public static void onTp2BedAbilities(ClientPacketListener handler, ClientboundPlayerAbilitiesPacket pkt) {
      if (ready()) TP2Bed.performAction(handler, pkt.isFlying());
   }

   public static void onTp2BedGameMode(ClientPacketListener handler, ClientboundGameEventPacket pkt) {
      if (ready()) TP2Bed.performAction(handler, pkt);
   }

   public static void onTp2BedRespawn(ClientPacketListener handler) {
      if (ready()) TP2Bed.performAction(handler);
   }

   public static boolean onTp2BedPosition(ClientPacketListener handler, ClientboundPlayerPositionPacket pkt) {
      restoreClientRotation = false;
      return ready() && TP2Bed.isValid(handler, pkt);
   }

   public static void applyRotationBeforePositionUpdate() {
      if (!ready()) return;
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         restoreClientRotation = true;
         savedClientYaw = player.getYRot();
         savedClientPitch = player.getXRot();
         Rotation rot = getPositionUpdateRotation();
         player.setYRot(Disabler.normalizeYawDiff(rot.yaw, RotationManager.getServerRotation().yaw));
         player.setXRot(rot.getPitch());
      }
   }

   private static Rotation getPositionUpdateRotation() {
      if (RotationManager.currentRotation != null) {
         return RotationManager.currentRotation;
      }
      return RotationManager.mc.player != null
         ? new Rotation(RotationManager.mc.player.getYRot(), RotationManager.mc.player.getXRot())
         : new Rotation(0.0F, 0.0F);
   }

   public static void onHandleMovePlayerTail(ClientPacketListener handler, ClientboundPlayerPositionPacket pkt) {
      if (!ready()) return;
      TP2Bed.performActionEx(handler);
      if (restoreClientRotation) {
         restoreClientRotation = false;
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null) {
            McAccess.setFloat(LocalPlayer.class, player, "yRotLast", player.getYRot());
            McAccess.setFloat(LocalPlayer.class, player, "xRotLast", player.getXRot());
            player.setYRot(savedClientYaw);
            player.setXRot(savedClientPitch);
         }
      }
      if (PacketDispatchHook.isActive()) {
         PacketDispatchHook.performAction();
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(pkt));
      }
   }

   public static void onEnterReconfiguration() {
      if (ready()) Southside.INSTANCE.getEventBus().postEvent(ServerJoinEvent.INSTANCE);
   }

   public static void wrapOnCustomPayload(ClientPacketListener handler, CustomPacketPayload payload) {
      if (ready()) Southside.INSTANCE.getEventBus().postEvent(new CustomPayloadEvent(payload));
      McAccess.invoke(ClientPacketListener.class, handler, "handleUnknownCustomPayload", new Class<?>[]{CustomPacketPayload.class}, payload);
   }

   public static Boolean onSetValuesFromPositionPacketHead(PositionMoveRotation pos, Set<Relative> rels, Entity entity, boolean flag) {
      if (entity instanceof RemotePlayer remote) {
         StateStore.RemoteInterpState st = StateStore.remoteInterp(remote);
         PositionMoveRotation p2 = PositionMoveRotation.of(entity);
         PositionMoveRotation p3 = PositionMoveRotation.calculateAbsolute(p2, pos, rels);
         boolean far = p2.position().distanceToSqr(p3.position()) > 4096.0;
         if (flag && !far) {
            entity.getInterpolation().interpolateTo(p3.position(), p3.yRot(), p3.xRot());
            entity.setDeltaMovement(p3.deltaMovement());
            return Boolean.TRUE;
         }
         if (ServerPacketManager.active) {
            synchronized (ServerPacketManager.linkedBlockingQueue) {
               ServerPacketManager.linkedBlockingQueue.add((Runnable) () -> {
                  st.lastServerPos = p3.position();
                  EntityHooks.setRemoteInterpTarget(remote, p3.position());
                  entity.setPos(p3.position());
               });
            }
            entity.setPosRaw(p3.position().x, p3.position().y, p3.position().z);
         } else {
            st.lastServerPos = p3.position();
            EntityHooks.setRemoteInterpTarget(remote, p3.position());
            entity.setPos(p3.position());
         }
         entity.setDeltaMovement(p3.deltaMovement());
         entity.setYRot(p3.yRot());
         entity.setXRot(p3.xRot());
         PositionMoveRotation p4 = new PositionMoveRotation(entity.oldPosition(), Vec3.ZERO, entity.yRotO, entity.xRotO);
         PositionMoveRotation p5 = PositionMoveRotation.calculateAbsolute(p4, pos, rels);
         entity.setOldPosAndRot(p5.position(), p5.yRot(), p5.xRot());
         return Boolean.FALSE;
      }
      return null;
   }

   public static void captureWorldBeforeJoin(ClientPacketListener handler) {
      ClientLevel level = McAccess.getObject(ClientPacketListener.class, handler, "level");
      worldAlreadyLoaded = level != null;
   }

   public static void beforePlayerJoinsWorld() {
      if (ready()) Southside.INSTANCE.getEventBus().postEvent(NetworkReadyEvent.INSTANCE);
   }

   public static void afterPlayerJoinsWorld() {
      if (!ready()) return;
      if (worldAlreadyLoaded) {
         Southside.INSTANCE.getEventBus().postEvent(ServerJoinEvent.INSTANCE);
      }
      Southside.INSTANCE.getEventBus().postEvent(WorldJoinEvent.INSTANCE);
   }

   public static String modifySendChat(String text) {
      if (!ready() || Southside.INSTANCE.getModuleManager() == null) return text;
      return Southside.INSTANCE.getModuleManager().getModule(ChatBypass.class).isEnabled() ? ChatBypass.formatText(text) : text;
   }

   public static boolean onSendChatHead(String text) {
      if (!ready()) return false;
      MessageEvent event = new MessageEvent(text);
      Southside.INSTANCE.getEventBus().postCancellable(event);
      if (text.startsWith(".")) {
         try {
            Southside.INSTANCE.getCommandManager().applyText(text.substring(1));
         } catch (CommandSyntaxException e) {
            String msg = e.getMessage();
            if (msg != null && Minecraft.getInstance().gui != null) {
               Minecraft.getInstance().gui.getChat().addMessage(
                  Component.empty().append(IText.TEXT).append(Component.literal(msg).setStyle(Style.EMPTY.withColor(ChatFormatting.RED)))
               );
            }
         }
         IMinecraft.mc.gui.getChat().addRecentChat(text);
         return true;
      }
      return event.isCancelled();
   }

   public static void onAppliedBlock(ClientboundBlockUpdatePacket pkt) {
      if (ready() && PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(pkt));
      }
   }

   public static void onAppliedBlocks(ClientboundSectionBlocksUpdatePacket pkt) {
      if (ready() && PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(pkt));
      }
   }

   public static void onAppliedSequence(ClientboundBlockChangedAckPacket pkt) {
      if (ready() && PacketDispatchHook.isActive()) {
         Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry(pkt));
      }
   }

   // ---- ClientCommonPacketListenerImpl hooks ----

   public static boolean onHandleCustomPayloadCommon(ClientCommonPacketListenerImpl handler, ClientboundCustomPayloadPacket packet) {
      if (!ready()) return false;
      if (packet.payload() instanceof CustomPayloadHelper.Class8710Impl payload) {
         Minecraft mc = McAccess.getObject(ClientCommonPacketListenerImpl.class, handler, "minecraft");
         net.minecraft.network.protocol.PacketUtils.ensureRunningOnSameThread(packet, handler, mc.packetProcessor());
         Southside.INSTANCE.getEventBus().postEvent(new CustomPayloadEvent(payload));
         return true;
      }
      return false;
   }

   public static void onPacketErrorCommon(Packet<?> packet, Exception e) {
      if (Southside.LOGGER != null) {
         Southside.LOGGER.error("Unexpected error in ClientCommonPacketListenerImpl", e);
      }
   }

   // ---- MultiPlayerGameMode hooks ----

   private static void applyInteractRotation(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player == player) {
         savedInteractYaw = player.getYRot();
         savedInteractPitch = player.getXRot();
         Rotation rot = RotationManager.getActiveRotation();
         player.setYRot(Disabler.normalizeYawDiff(rot.yaw, RotationManager.getServerRotation().yaw));
         player.setXRot(rot.pitch);
         Disabler.postDelayPackets(true);
      }
   }

   private static void restoreInteractRotation(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player == player) {
         player.setYRot(savedInteractYaw);
         player.setXRot(savedInteractPitch);
         Disabler.postDelayPackets(false);
      }
   }

   public static boolean onAttackPre(Entity entity) {
      if (!ready()) return false;
      EntityEvent ev = new EntityEvent(entity, Stage.PRE);
      Southside.INSTANCE.getEventBus().postCancellable(ev);
      return ev.isCancelled();
   }

   public static void onAttackPost(Entity entity) {
      if (!ready()) return;
      Southside.INSTANCE.getEventBus().postCancellable(new EntityEvent(entity, Stage.POST));
   }

   public static boolean shouldSkipSyncSlot() {
      return InteractionStateFlags.active;
   }

   public static void onUseItemHead(Player player) {
      if (ready()) applyInteractRotation(player);
   }

   public static void onUseItemReturn(Player player) {
      if (ready()) restoreInteractRotation(player);
   }

   public static InteractionResult onInteractAtHead(Player player, Entity entity, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && entity instanceof IslandVisitorEntity visitor && player.isShiftKeyDown()) {
         IslandVisitorEntity.performAction(visitor, player);
         return InteractionResult.SUCCESS;
      }
      return null;
   }

   // ---- DiscardedPayload.codec & PacketUtils.ensureRunningOnSameThread ----

   @SuppressWarnings({"rawtypes", "unchecked"})
   public static StreamCodec provideSouthsidePayloadCodec(Identifier id) {
      if (AntiNick.S2CEVENT_ID.equals(id) || CustomPayloadHelper.identifiers.contains(id)) {
         return CustomPayloadHelper.Class8710Impl.getPacketCodec(id);
      }
      return null;
   }

   public static <T extends PacketListener> void ensureRunningOnSameThread(Packet<T> packet, T listener, PacketProcessor processor) {
      Logger logger = McAccess.getStaticObject(net.minecraft.network.protocol.PacketUtils.class, "LOGGER");
      ProtectionUtils.onEnsureRunningOnSameThread(logger, packet, listener, processor);
   }
}
