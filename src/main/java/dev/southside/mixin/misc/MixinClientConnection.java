package dev.southside.mixin.misc;

import dev.southside.Southside;
import dev.southside.event.EventBus;
import dev.southside.event.TransferOrigin;
import dev.southside.event.events.ConnectionEvent;
import dev.southside.event.events.DirectionEvent;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.utils.BlinkUtils;
import dev.southside.utils.PingSpoofManager;
import dev.southside.utils.PacketUtils;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.ServerPacketManager;
import dev.southside.utils.PacketSentEvent;
import dev.southside.utils.MovementFreezeManager;
import dev.southside.utils.MovementUtils;
import dev.southside.utils.heypixel.HeypixelViaversionItemTransfer;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.server.RunningOnDifferentThreadException;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class MixinClientConnection {
   @Shadow
   @Nullable
   private volatile PacketListener packetListener;
   @Shadow
   @Nullable
   private volatile PacketListener disconnectListener;
   @Shadow
   @Final
   private static Logger LOGGER;
   @Shadow
   private Channel channel;
   @Shadow
   private int receivedPackets;

   @Shadow
   public void send(Packet<?> packet, @Nullable ChannelFutureListener sendListener) {
   }

   @Shadow
   private static <T extends PacketListener> void genericsFtw(Packet<T> packet, PacketListener packetListener2) {
   }

   @Shadow
   public void disconnect(Component text) {
   }

   @Inject(
      method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void beforePacketRead(ChannelHandlerContext channelHandlerContext, Packet<?> packet, CallbackInfo ci) {
      if (this.shouldCancelConnectionPacket(packet, TransferOrigin.RECEIVE)) {
         ci.cancel();
      }
   }

   @Inject(
      method = "doSendPacket(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void beforePacketSend(Packet<?> packet, ChannelFutureListener packetCallbacks, boolean flag, CallbackInfo ci) {
      if (this.shouldCancelConnectionPacket(packet, TransferOrigin.SEND)) {
         ci.cancel();
      }
   }

   @Unique
   private boolean shouldCancelConnectionPacket(Packet<?> packet, TransferOrigin transferOrigin) {
      EventBus eventBus = Southside.INSTANCE.getEventBus();
      PacketListener packetListener2 = this.packetListener == null ? this.disconnectListener : this.packetListener;
      ConnectionEvent connectionEvent = new ConnectionEvent((Connection)(Object)this, packetListener2, packet, transferOrigin);
      return eventBus.postCancellable(connectionEvent).isCancelled();
   }

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   public void send(Packet<?> packet) {
      DirectionEvent directionEvent = new DirectionEvent(TransferOrigin.SEND, packet, (Connection)(Object)this);
      PacketUtils.trackMovementPacket(directionEvent.getPacket());
      if (!Southside.INSTANCE.getEventBus().postCancellable(directionEvent).isCancelled()) {
         if (BlinkUtils.handleOutgoingPacket(directionEvent.getPacket())) {
            this.send(directionEvent.getPacket(), null);
            Southside.INSTANCE.getEventBus().dispatch(new PacketSentEvent(directionEvent.getPacket()));
         }
      }
   }

   /**
    * @author 尹宣语
    * @reason 尹宣语
    */
   @Overwrite
   public void channelRead0(ChannelHandlerContext channelHandlerContext, Packet<?> packet) {
      if (this.channel.isOpen()) {
         PacketListener packetListener2 = this.packetListener;
         if (packetListener2 == null) {
            throw new IllegalStateException("Received a packet before the packet listener was initialized");
         }

         if (!(packet instanceof ClientboundBundlePacket bundleS2CPacket)) {
            Packet packet2 = HeypixelViaversionItemTransfer.transferStack(packet);
            if (this.prepareIncomingPacket(packet2) && packetListener2.shouldHandleMessage(packet2)) {
               try {
                  genericsFtw(packet2, packetListener2);
               } catch (RunningOnDifferentThreadException e) {
               } catch (RejectedExecutionException e2) {
                  this.disconnect(Component.translatable("multiplayer.disconnect.server_shutdown"));
               } catch (ClassCastException e3) {
                  LOGGER.error("Received {} that couldn't be processed", packet2.getClass(), e3);
                  this.disconnect(Component.translatable("multiplayer.disconnect.invalid_packet"));
               }

               this.receivedPackets++;
            }
         } else {
            for (Packet packet3 : bundleS2CPacket.subPackets()) {
               this.handleBundledPacket(packet3, packetListener2);
            }
         }
      }
   }

   @Unique
   private void handleBundledPacket(Packet<?> packet, PacketListener packetListener2) {
      Packet packet2 = HeypixelViaversionItemTransfer.transferStack(packet);
      if (this.prepareIncomingPacket(packet2)) {
         try {
            genericsFtw(packet2, packetListener2);
         } catch (RunningOnDifferentThreadException e) {
         }
      }
   }

   @Unique
   private boolean prepareIncomingPacket(Packet<?> packet) {
      this.updateSprintState(packet);
      if (PingSpoofManager.shouldHandlePacket(packet)) {
         return false;
      }

      if (Disabler.isValidEx() && Disabler.isValidAlt()) {
         Minecraft.getInstance().execute(() -> Disabler.postDelayPackets(packet));
         return false;
      }

      if (packet instanceof ClientboundSystemChatPacket gameMessageS2CPacket && gameMessageS2CPacket.content().getString().contains("Veta")) {
         Southside.INSTANCE.setInitialized(true);
      }

      DirectionEvent directionEvent = new DirectionEvent(TransferOrigin.RECEIVE, packet, (Connection)(Object)this);
      if (!Southside.INSTANCE.getEventBus().postCancellable(directionEvent).isCancelled() && !ServerPacketManager.shouldHandlePacket(packet)) {
         MovementFreezeManager.handlePacket(packet);
         return true;
      } else {
         return false;
      }
   }

   @Unique
   private void updateSprintState(Packet<?> packet) {
      if (packet instanceof ClientboundSetEntityDataPacket entityTrackerUpdateS2CPacket) {
         int n;
         List list;
         try {
            n = entityTrackerUpdateS2CPacket.id();
            list = entityTrackerUpdateS2CPacket.packedItems();
         } catch (Throwable e) {
            throw new MatchException(e.toString(), e);
         }

         if (IMinecraft.mc.player != null && n == IMinecraft.mc.player.getId()) {
            for (Object obj : list) {
               DataValue serializedEntry = (DataValue)obj;
               if (serializedEntry.id() == 0 && serializedEntry.value() instanceof Byte val) {
                  MovementUtils.active = (val & 8) != 0;
               }
            }
         }
      }
   }
}
