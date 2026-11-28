package dev.southside.utils;

import com.google.gson.annotations.SerializedName;
import dev.southside.event.EventTarget;
import dev.southside.event.Stage;
import dev.southside.event.events.StateEvent;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public class CustomPayloadHelper implements IMinecraft {
   public static final List<Runnable> runnables = new ArrayList<>();
   public static final List<Identifier> identifiers = new ArrayList<>();
   private static final long DEFAULT_LONG = -6741983449280579276L;

   public static void performAction(Identifier id) {
      if (!identifiers.contains(id)) {
         identifiers.add(id);
      }
   }

   public static void sendPacket(Identifier id, FriendlyByteBuf buf) {
      if (mc.getConnection() != null) {
         mc.getConnection().send(new ServerboundCustomPayloadPacket(new CustomPayloadHelper.Class8710Impl(id, buf)));
      }
   }

   public static void writeBytes(FriendlyByteBuf buf, FriendlyByteBuf buf2) {
      buf.writeBytes(buf2.copy());
   }

   public static void performAction(FriendlyByteBuf buf) {
      int n = buf.readableBytes();
      if (n < 0 || n > (int)DEFAULT_LONG) {
         throw new IllegalArgumentException("Payload may not be larger than 1145140 bytes");
      }
   }

   public static void runTask(Runnable action) {
      runnables.add(action);
   }

   @EventTarget(priority = 11451)
   public static void onState(StateEvent stateEvent) {
      if (stateEvent.state == Stage.PRE && isValid() && mc.getConnection() != null) {
         for (Runnable action : runnables) {
            action.run();
         }

         runnables.clear();
      }
   }

   public static FriendlyByteBuf getPacketByteBuf(FriendlyByteBuf buf) {
      performAction(buf);
      FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
      buf2.writeBytes(buf.copy());
      buf.skipBytes(buf.readableBytes());
      return buf2;
   }

   public static boolean isValid() {
      return mc != null && mc.player != null && mc.level != null;
   }

   public static class Class8710Impl implements CustomPacketPayload {
      @SerializedName("channel")
      public Identifier channel;
      @SerializedName("data")
      public FriendlyByteBuf data;

      public static CustomPayloadHelper.Class8710Impl getClass8710Impl2(Identifier id, FriendlyByteBuf buf) {
         return new CustomPayloadHelper.Class8710Impl(id, CustomPayloadHelper.getPacketByteBuf(buf));
      }

      public Type<? extends CustomPacketPayload> type() {
         return new Type(this.channel);
      }

      public static StreamCodec<FriendlyByteBuf, CustomPayloadHelper.Class8710Impl> getPacketCodec(Identifier id) {
         return CustomPacketPayload.codec(CustomPayloadHelper.Class8710Impl::performAction, buf -> getClass8710Impl2(id, buf));
      }

      public Class8710Impl(Identifier id, FriendlyByteBuf buf) {
         this.channel = id;
         this.data = buf;
      }

      public void performAction(FriendlyByteBuf buf) {
         CustomPayloadHelper.writeBytes(buf, this.data);
      }
   }
}
