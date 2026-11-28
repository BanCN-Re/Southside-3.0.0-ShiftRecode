package dev.southside.mixin.misc;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.southside.Southside;
import dev.southside.event.events.ServerJoinEvent;
import dev.southside.event.events.WorldJoinEvent;
import dev.southside.event.events.CustomPayloadEvent;
import dev.southside.event.events.MessageEvent;
import dev.southside.module.impl.misc.ChatBypass;
import dev.southside.module.impl.misc.Disabler;
import dev.southside.module.impl.movement.TP2Bed;
import dev.southside.utils.NetworkReadyEvent;
import dev.southside.utils.IEntityInterpolation;
import dev.southside.utils.IMinecraft;
import dev.southside.utils.IText;
import dev.southside.utils.ServerPacketManager;
import dev.southside.utils.RotationManager;
import dev.southside.utils.Rotation;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPacketListener.class)
public class MixinClientPlayNetworkHandler {
   @Unique
   private float savedClientYaw;
   @Unique
   private float savedClientPitch;
   @Unique
   private boolean restoreClientRotation;
   @Shadow
   private ClientLevel level;
   @Unique
   private boolean worldAlreadyLoaded;

   @Inject(
      method = "handlePlayerAbilities",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
         shift = Shift.AFTER
      )
   )
   private void onTp2BedAbilities(ClientboundPlayerAbilitiesPacket playerAbilitiesS2CPacket, CallbackInfo ci) {
      TP2Bed.performAction((ClientPacketListener)(Object)this, playerAbilitiesS2CPacket.isFlying());
   }

   @Inject(
      method = "handleGameEvent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
         shift = Shift.AFTER
      )
   )
   private void onTp2BedGameMode(ClientboundGameEventPacket gameStateChangeS2CPacket, CallbackInfo ci) {
      TP2Bed.performAction((ClientPacketListener)(Object)this, gameStateChangeS2CPacket);
   }

   @Inject(
      method = "handleRespawn",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
         shift = Shift.AFTER
      )
   )
   private void onTp2BedRespawn(ClientboundRespawnPacket playerRespawnS2CPacket, CallbackInfo ci) {
      TP2Bed.performAction((ClientPacketListener)(Object)this);
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
         shift = Shift.AFTER
      ),
      cancellable = true
   )
   private void onTp2BedPosition(ClientboundPlayerPositionPacket playerPositionLookS2CPacket, CallbackInfo ci) {
      this.restoreClientRotation = false;
      if (TP2Bed.isValid((ClientPacketListener)(Object)this, playerPositionLookS2CPacket)) {
         ci.cancel();
      }
   }

   @Inject(method = "handleMovePlayer", at = @At("TAIL"))
   private void afterTp2BedPosition(ClientboundPlayerPositionPacket playerPositionLookS2CPacket, CallbackInfo ci) {
      TP2Bed.performActionEx((ClientPacketListener)(Object)this);
   }

   @Inject(
      method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
      at = @At("TAIL")
   )
   public void restoreRotationAfterPositionUpdate(ClientboundPlayerPositionPacket playerPositionLookS2CPacket, CallbackInfo ci) {
      if (this.restoreClientRotation) {
         this.restoreClientRotation = false;
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null) {
            player.yRotLast = player.getYRot();
            player.xRotLast = player.getXRot();
            player.setYRot(this.savedClientYaw);
            player.setXRot(this.savedClientPitch);
         }
      }
   }

   @Inject(
      method = "handleConfigurationStart(Lnet/minecraft/network/protocol/game/ClientboundStartConfigurationPacket;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V",
         shift = Shift.AFTER
      )
   )
   private void onEnterReconfiguration(ClientboundStartConfigurationPacket enterReconfigurationS2CPacket, CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().postEvent(ServerJoinEvent.INSTANCE);
   }

   @WrapOperation(
      method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;handleUnknownCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"
      )
   )
   private void wrapOnCustomPayload(ClientPacketListener networkHandler, CustomPacketPayload customPayload, Operation<Void> operation) {
      Southside.INSTANCE.getEventBus().postEvent(new CustomPayloadEvent(customPayload));
      operation.call(new Object[]{networkHandler, customPayload});
   }

   @Inject(
      method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
         shift = Shift.BEFORE
      )
   )
   public void applyRotationBeforePositionUpdate(ClientboundPlayerPositionPacket playerPositionLookS2CPacket, CallbackInfo ci) {
      if (Minecraft.getInstance().player != null) {
         this.restoreClientRotation = true;
         this.savedClientYaw = Minecraft.getInstance().player.getYRot();
         this.savedClientPitch = Minecraft.getInstance().player.getXRot();
         LocalPlayer player = Minecraft.getInstance().player;
         Rotation positionUpdateRotation = getPositionUpdateRotation();
         player.setYRot(Disabler.normalizeYawDiff(positionUpdateRotation.yaw, RotationManager.getServerRotation().yaw));
         LocalPlayer player2 = Minecraft.getInstance().player;
         Rotation positionUpdateRotation2 = getPositionUpdateRotation();
         player2.setXRot(positionUpdateRotation2.getPitch());
      }
   }

   @Unique
   private static Rotation getPositionUpdateRotation() {
      if (RotationManager.currentRotation != null) {
         return RotationManager.currentRotation;
      } else {
         return RotationManager.mc.player != null ? new Rotation(RotationManager.mc.player.getYRot(), RotationManager.mc.player.getXRot()) : new Rotation(0.0F, 0.0F);
      }
   }

   @Inject(
      method = "setValuesFromPositionPacket(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void onSetPositionHead(PositionMoveRotation playerPosition, Set<Relative> set, Entity entity, boolean flag, CallbackInfoReturnable<Boolean> cir) {
      if (entity instanceof RemotePlayer otherClientPlayerEntity) {
         IEntityInterpolation ientityinterpolation = (IEntityInterpolation)otherClientPlayerEntity;
         PositionMoveRotation playerPosition2 = PositionMoveRotation.ofEntityUsingLerpTarget(entity);
         PositionMoveRotation playerPosition3 = PositionMoveRotation.calculateAbsolute(playerPosition2, playerPosition, set);
         boolean flag2 = playerPosition2.position().distanceToSqr(playerPosition3.position()) > 4096.0;
         if (flag && !flag2) {
            entity.lerpTo(playerPosition3.position().x(), playerPosition3.position().y(), playerPosition3.position().z(), playerPosition3.yRot(), playerPosition3.xRot(), 3);
            entity.setDeltaMovement(playerPosition3.deltaMovement());
            cir.setReturnValue(true);
         } else {
            if (ServerPacketManager.active) {
               synchronized (ServerPacketManager.linkedBlockingQueue) {
                  ServerPacketManager.linkedBlockingQueue.add((Runnable)() -> {
                     ientityinterpolation.setInterpolatedPosition(playerPosition3.position());
                     ientityinterpolation.setTargetPosition(playerPosition3.position());
                     entity.setPos(playerPosition3.position());
                  });
               }

               entity.setPosRaw(playerPosition3.position().x, playerPosition3.position().y, playerPosition3.position().z);
            } else {
               ientityinterpolation.setInterpolatedPosition(playerPosition3.position());
               ientityinterpolation.setTargetPosition(playerPosition3.position());
               entity.setPos(playerPosition3.position());
            }

            entity.setDeltaMovement(playerPosition3.deltaMovement());
            entity.setYRot(playerPosition3.yRot());
            entity.setXRot(playerPosition3.xRot());
            PositionMoveRotation playerPosition4 = new PositionMoveRotation(entity.oldPosition(), Vec3.ZERO, entity.yRotO, entity.xRotO);
            PositionMoveRotation playerPosition5 = PositionMoveRotation.calculateAbsolute(playerPosition4, playerPosition, set);
            entity.setOldPosAndRot(playerPosition5.position(), playerPosition5.yRot(), playerPosition5.xRot());
            cir.setReturnValue(false);
         }
      }
   }

   @Inject(
      method = "handleLogin(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addEntity(Lnet/minecraft/world/entity/Entity;)V", shift = Shift.BEFORE)
   )
   private void beforePlayerJoinsWorld(ClientboundLoginPacket gameJoinS2CPacket, CallbackInfo ci) {
      Southside.INSTANCE.getEventBus().postEvent(NetworkReadyEvent.INSTANCE);
   }

   @Inject(
      method = "handleLogin(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;resetPos()V", shift = Shift.AFTER)
   )
   private void afterPlayerJoinsWorld(ClientboundLoginPacket gameJoinS2CPacket, CallbackInfo ci) {
      if (this.worldAlreadyLoaded) {
         Southside.INSTANCE.getEventBus().postEvent(ServerJoinEvent.INSTANCE);
      }

      Southside.INSTANCE.getEventBus().postEvent(WorldJoinEvent.INSTANCE);
   }

   @ModifyVariable(
      method = "sendChat(Ljava/lang/String;)V",
      at = @At("HEAD"),
      ordinal = 0,
      argsOnly = true
   )
   private String modifySendChatMessage(String text) {
      return Southside.INSTANCE.getModuleManager().getModule(ChatBypass.class).isEnabled() ? ChatBypass.formatText(text) : text;
   }

   @Inject(method = "sendChat(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
   private void onSendChatMessageHead(String text, CallbackInfo ci) {
      MessageEvent messageEvent = new MessageEvent(text);
      Southside.INSTANCE.getEventBus().postCancellable(messageEvent);
      if (text.startsWith(".")) {
         try {
            Southside.INSTANCE.getCommandManager().applyText(text.substring(1));
         } catch (CommandSyntaxException e) {
            String message = e.getMessage();
            if (message != null && Minecraft.getInstance().gui != null) {
               Minecraft.getInstance()
                  .gui
                  .getChat()
                  .addMessage(Component.empty().append(IText.TEXT).append(Component.literal(message).setStyle(Style.EMPTY.withColor(ChatFormatting.RED))));
            }
         }

         IMinecraft.mc.gui.getChat().addRecentChat(text);
         ci.cancel();
      }

      if (messageEvent.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(
      method = "handleLogin(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V",
      at = @At("HEAD")
   )
   private void captureWorldBeforeJoin(ClientboundLoginPacket gameJoinS2CPacket, CallbackInfo ci) {
      this.worldAlreadyLoaded = this.level != null;
   }
}
