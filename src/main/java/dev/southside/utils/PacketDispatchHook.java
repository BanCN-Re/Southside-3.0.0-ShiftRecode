package dev.southside.utils;

import dev.southside.Southside;
import io.netty.channel.ChannelFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

public final class PacketDispatchHook {
   private static volatile long timestamp;
   private static volatile boolean active;
   private static Connection clientConnection;
   private static Vec3 vector;
   private static Rotation rotation;

   private PacketDispatchHook() {
   }

   public static void setActive(boolean flag) {
      active = false;
      performAction();
      active = flag;
   }

   public static boolean isActive() {
      return active;
   }

   public static void performAction(Connection connection, Packet<?> packet, ChannelFuture channelFuture) {
      long l = timestamp;
      if (active) {
         ServerboundMovePlayerPacket playerMoveC2SPacket = packet instanceof ServerboundMovePlayerPacket playerMoveC2SPacket2 ? playerMoveC2SPacket2 : null;
         Vec3 vec = playerMoveC2SPacket != null && playerMoveC2SPacket.hasPosition() ? new Vec3(playerMoveC2SPacket.getX(0.0), playerMoveC2SPacket.getY(0.0), playerMoveC2SPacket.getZ(0.0)) : null;
         Rotation rotation2 = playerMoveC2SPacket != null && playerMoveC2SPacket.hasRotation() ? new Rotation(playerMoveC2SPacket.getYRot(0.0F), playerMoveC2SPacket.getXRot(0.0F)) : null;
         channelFuture.addListener(future -> Minecraft.getInstance().execute(() -> {
            Minecraft instance = Minecraft.getInstance();
            if (active && l == timestamp && instance.getConnection() != null && instance.getConnection().getConnection() == connection) {
               if (clientConnection != connection) {
                  clientConnection = connection;
                  vector = null;
                  rotation = null;
               }

               if (!future.isSuccess()) {
                  performAction();
               } else {
                  if (vec != null) {
                     vector = vec;
                  }

                  if (rotation2 != null) {
                     rotation = rotation2;
                  }
               }

               Southside.INSTANCE.getEventBus().dispatch(new PacketDispatchHook.Entry2(packet, future.isSuccess()));
            }
         }));
      }
   }

   public static void performAction() {
      timestamp++;
      clientConnection = null;
      vector = null;
      rotation = null;
   }

   public static Rotation getRotation() {
      return rotation;
   }

   public static Vec3 getVector() {
      return vector;
   }

   public record Entry(Packet<?> packet) {
      public Packet<?> getPacket() {
         return this.packet;
      }
   }

   public record Entry2(Packet<?> packet, boolean success) {
      public Packet<?> getPacket() {
         return this.packet;
      }

      public boolean isSuccess() {
         return this.success;
      }
   }
}
