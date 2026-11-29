package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class NetworkPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/NetworkHooks";

   private NetworkPatches() {
   }

   public static void register(PatchEngine engine) {
      // 1. Connection
      engine.register("net/minecraft/network/Connection", cn -> {
         boolean mod = false;
         MethodNode send1 = AsmUtils.findMethod(cn, "send", "(Lnet/minecraft/network/protocol/Packet;)V");
         if (send1 != null) {
            AsmUtils.delegateWholeMethod(send1, HOOKS, "connectionSend", "(Lnet/minecraft/network/Connection;Lnet/minecraft/network/protocol/Packet;)V");
            mod = true;
         }
         MethodNode read0 = AsmUtils.findMethod(cn, "channelRead0", "(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V");
         if (read0 != null) {
            AsmUtils.delegateWholeMethod(read0, HOOKS, "connectionChannelRead0", "(Lnet/minecraft/network/Connection;Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V");
            mod = true;
         }
         MethodNode doSend = AsmUtils.findMethod(cn, "doSendPacket", "(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V");
         if (doSend != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforePacketSend", "(Lnet/minecraft/network/Connection;Lnet/minecraft/network/protocol/Packet;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(doSend, head);

            // Wrap Channel.writeAndFlush and Channel.write with Connection receiver
            for (MethodInsnNode min : AsmUtils.findInvokes(doSend, "io/netty/channel/Channel", "writeAndFlush", "(Ljava/lang/Object;)Lio/netty/channel/ChannelFuture;")) {
               InsnList pre = new InsnList();
               int objTmp = doSend.maxLocals + 10;
               int chTmp = doSend.maxLocals + 11;
               pre.add(new VarInsnNode(ASTORE, objTmp));
               pre.add(new VarInsnNode(ASTORE, chTmp));
               pre.add(new VarInsnNode(ALOAD, 0));
               pre.add(new VarInsnNode(ALOAD, chTmp));
               pre.add(new VarInsnNode(ALOAD, objTmp));
               doSend.instructions.insertBefore(min, pre);
               doSend.instructions.set(min, new MethodInsnNode(INVOKESTATIC, HOOKS, "observeFlushedWrite",
                  "(Lnet/minecraft/network/Connection;Lio/netty/channel/Channel;Ljava/lang/Object;)Lio/netty/channel/ChannelFuture;", false));
            }
            for (MethodInsnNode min : AsmUtils.findInvokes(doSend, "io/netty/channel/Channel", "write", "(Ljava/lang/Object;)Lio/netty/channel/ChannelFuture;")) {
               InsnList pre = new InsnList();
               int objTmp = doSend.maxLocals + 10;
               int chTmp = doSend.maxLocals + 11;
               pre.add(new VarInsnNode(ASTORE, objTmp));
               pre.add(new VarInsnNode(ASTORE, chTmp));
               pre.add(new VarInsnNode(ALOAD, 0));
               pre.add(new VarInsnNode(ALOAD, chTmp));
               pre.add(new VarInsnNode(ALOAD, objTmp));
               doSend.instructions.insertBefore(min, pre);
               doSend.instructions.set(min, new MethodInsnNode(INVOKESTATIC, HOOKS, "observeWrite",
                  "(Lnet/minecraft/network/Connection;Lio/netty/channel/Channel;Ljava/lang/Object;)Lio/netty/channel/ChannelFuture;", false));
            }
            mod = true;
         }
         return mod;
      });

      // 2. ClientPacketListener
      engine.register("net/minecraft/client/multiplayer/ClientPacketListener", cn -> {
         boolean mod = false;
         String puOwner = "net/minecraft/network/protocol/PacketUtils";
         String puName = "ensureRunningOnSameThread";
         String puDesc = "(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V";

         MethodNode ab = AsmUtils.findMethod(cn, "handlePlayerAbilities", "(Lnet/minecraft/network/protocol/game/ClientboundPlayerAbilitiesPacket;)V");
         if (ab != null) {
            AsmUtils.injectAfterInvoke(ab, puOwner, puName, puDesc, 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTp2BedAbilities", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;Lnet/minecraft/network/protocol/game/ClientboundPlayerAbilitiesPacket;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode ge = AsmUtils.findMethod(cn, "handleGameEvent", "(Lnet/minecraft/network/protocol/game/ClientboundGameEventPacket;)V");
         if (ge != null) {
            AsmUtils.injectAfterInvoke(ge, puOwner, puName, puDesc, 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTp2BedGameMode", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;Lnet/minecraft/network/protocol/game/ClientboundGameEventPacket;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode resp = AsmUtils.findMethod(cn, "handleRespawn", "(Lnet/minecraft/network/protocol/game/ClientboundRespawnPacket;)V");
         if (resp != null) {
            AsmUtils.injectAfterInvoke(resp, puOwner, puName, puDesc, 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTp2BedRespawn", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode mp = AsmUtils.findMethod(cn, "handleMovePlayer", "(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V");
         if (mp != null) {
            AsmUtils.injectBeforeReturns(mp, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onHandleMovePlayerTail", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(mp, puOwner, puName, puDesc, 0, () -> {
               InsnList il = new InsnList();
               LabelNode cont = new LabelNode();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTp2BedPosition", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)Z", false));
               il.add(new JumpInsnNode(IFEQ, cont));
               il.add(new InsnNode(RETURN));
               il.add(cont);
               return il;
            });
            AsmUtils.injectBeforeInvoke(mp, "net/minecraft/client/multiplayer/ClientPacketListener", "setValuesFromPositionPacket",
               "(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z", 0, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "applyRotationBeforePositionUpdate", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode cfg = AsmUtils.findMethod(cn, "handleConfigurationStart", "(Lnet/minecraft/network/protocol/game/ClientboundStartConfigurationPacket;)V");
         if (cfg != null) {
            AsmUtils.injectAfterInvoke(cfg, puOwner, puName, puDesc, 0, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEnterReconfiguration", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode cp = AsmUtils.findMethod(cn, "handleCustomPayload", "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V");
         if (cp != null) {
            AsmUtils.redirectInvoke(cp, "net/minecraft/client/multiplayer/ClientPacketListener", "handleUnknownCustomPayload",
               "(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", -1,
               HOOKS, "wrapOnCustomPayload", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V");
            mod = true;
         }

         MethodNode svp = AsmUtils.findMethod(cn, "setValuesFromPositionPacket", "(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Z");
         if (svp != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new VarInsnNode(ILOAD, 3));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSetValuesFromPositionPacketHead",
               "(Lnet/minecraft/world/entity/PositionMoveRotation;Ljava/util/Set;Lnet/minecraft/world/entity/Entity;Z)Ljava/lang/Boolean;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false));
            head.add(new InsnNode(IRETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(svp, head);
            mod = true;
         }

         MethodNode login = AsmUtils.findMethod(cn, "handleLogin", "(Lnet/minecraft/network/protocol/game/ClientboundLoginPacket;)V");
         if (login != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "captureWorldBeforeJoin", "(Lnet/minecraft/client/multiplayer/ClientPacketListener;)V", false));
            AsmUtils.injectHead(login, head);

            AsmUtils.injectBeforeInvoke(login, "net/minecraft/client/multiplayer/ClientLevel", "addEntity", "(Lnet/minecraft/world/entity/Entity;)V", 0, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforePlayerJoinsWorld", "()V", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(login, "net/minecraft/client/player/LocalPlayer", "resetPos", "()V", 0, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "afterPlayerJoinsWorld", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode chat = AsmUtils.findMethod(cn, "sendChat", "(Ljava/lang/String;)V");
         if (chat != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifySendChat", "(Ljava/lang/String;)Ljava/lang/String;", false));
            head.add(new VarInsnNode(ASTORE, 1));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSendChatHead", "(Ljava/lang/String;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(chat, head);
            mod = true;
         }

         MethodNode bu = AsmUtils.findMethod(cn, "handleBlockUpdate", "(Lnet/minecraft/network/protocol/game/ClientboundBlockUpdatePacket;)V");
         if (bu != null) {
            AsmUtils.injectBeforeReturns(bu, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAppliedBlock", "(Lnet/minecraft/network/protocol/game/ClientboundBlockUpdatePacket;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode cbu = AsmUtils.findMethod(cn, "handleChunkBlocksUpdate", "(Lnet/minecraft/network/protocol/game/ClientboundSectionBlocksUpdatePacket;)V");
         if (cbu != null) {
            AsmUtils.injectBeforeReturns(cbu, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAppliedBlocks", "(Lnet/minecraft/network/protocol/game/ClientboundSectionBlocksUpdatePacket;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode bca = AsmUtils.findMethod(cn, "handleBlockChangedAck", "(Lnet/minecraft/network/protocol/game/ClientboundBlockChangedAckPacket;)V");
         if (bca != null) {
            AsmUtils.injectBeforeReturns(bca, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAppliedSequence", "(Lnet/minecraft/network/protocol/game/ClientboundBlockChangedAckPacket;)V", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 3. ClientCommonPacketListenerImpl
      engine.register("net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl", cn -> {
         boolean mod = false;
         MethodNode hcp = AsmUtils.findMethod(cn, "handleCustomPayload", "(Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)V");
         if (hcp != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onHandleCustomPayloadCommon",
               "(Lnet/minecraft/client/multiplayer/ClientCommonPacketListenerImpl;Lnet/minecraft/network/protocol/common/ClientboundCustomPayloadPacket;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(hcp, head);
            mod = true;
         }
         MethodNode err = AsmUtils.findMethod(cn, "onPacketError", "(Lnet/minecraft/network/protocol/Packet;Ljava/lang/Exception;)V");
         if (err != null) {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new VarInsnNode(ALOAD, 2));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onPacketErrorCommon", "(Lnet/minecraft/network/protocol/Packet;Ljava/lang/Exception;)V", false));
            il.add(new InsnNode(RETURN));
            err.instructions.clear();
            err.tryCatchBlocks.clear();
            if (err.localVariables != null) err.localVariables.clear();
            err.instructions.add(il);
            mod = true;
         }
         return mod;
      });

      // 4. MultiPlayerGameMode
      engine.register("net/minecraft/client/multiplayer/MultiPlayerGameMode", cn -> {
         boolean mod = false;
         MethodNode atk = AsmUtils.findMethod(cn, "attack", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V");
         if (atk != null) {
            AsmUtils.injectBeforeReturns(atk, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 2));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAttackPost", "(Lnet/minecraft/world/entity/Entity;)V", false));
               return il;
            });
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAttackPre", "(Lnet/minecraft/world/entity/Entity;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(atk, head);
            mod = true;
         }

         MethodNode sync = AsmUtils.findMethod(cn, "ensureHasSentCarriedItem", "()V");
         if (sync != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldSkipSyncSlot", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(sync, head);
            mod = true;
         }

         MethodNode ui = AsmUtils.findMethod(cn, "useItem", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;");
         if (ui != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onUseItemHead", "(Lnet/minecraft/world/entity/player/Player;)V", false));
            AsmUtils.injectHead(ui, head);
            AsmUtils.injectBeforeReturns(ui, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onUseItemReturn", "(Lnet/minecraft/world/entity/player/Player;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode uio = AsmUtils.findMethod(cn, "useItemOn", "(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;");
         if (uio != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onUseItemHead", "(Lnet/minecraft/world/entity/player/Player;)V", false));
            AsmUtils.injectHead(uio, head);
            AsmUtils.injectBeforeReturns(uio, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onUseItemReturn", "(Lnet/minecraft/world/entity/player/Player;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode ia = AsmUtils.findMethod(cn, "interactAt", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;");
         if (ia != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new VarInsnNode(ALOAD, 4));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onInteractAtHead", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new InsnNode(ARETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(ia, head);
            mod = true;
         }
         return mod;
      });

      // 5. DiscardedPayload.codec
      engine.register("net/minecraft/network/protocol/common/custom/DiscardedPayload", cn -> {
         MethodNode codec = AsmUtils.findMethod(cn, "codec", "(Lnet/minecraft/resources/Identifier;I)Lnet/minecraft/network/codec/StreamCodec;");
         if (codec == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "provideSouthsidePayloadCodec", "(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/network/codec/StreamCodec;", false));
         head.add(new InsnNode(DUP));
         head.add(new JumpInsnNode(IFNULL, cont));
         head.add(new InsnNode(ARETURN));
         head.add(cont);
         head.add(new InsnNode(POP));
         AsmUtils.injectHead(codec, head);
         return true;
      });

      // 6. PacketUtils.ensureRunningOnSameThread
      engine.register("net/minecraft/network/protocol/PacketUtils", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "ensureRunningOnSameThread", "(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V");
         if (m == null) return false;
         AsmUtils.delegateWholeMethod(m, HOOKS, "ensureRunningOnSameThread", "(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V");
         return true;
      });
   }
}
