package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class EntityPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/EntityHooks";

   private EntityPatches() {
   }

   public static void register(PatchEngine engine) {
      // 1. LocalPlayer
      engine.register("net/minecraft/client/player/LocalPlayer", cn -> {
         boolean mod = false;
         MethodNode sp = AsmUtils.findMethod(cn, "sendPosition", "()V");
         if (sp != null) {
            AsmUtils.delegateWholeMethod(sp, HOOKS, "sendPosition", "(Lnet/minecraft/client/player/LocalPlayer;)V");
            mod = true;
         }
         MethodNode sprint = AsmUtils.findMethod(cn, "sendIsSprintingIfNeeded", "()V");
         if (sprint != null) {
            AsmUtils.delegateWholeMethod(sprint, HOOKS, "sendIsSprintingIfNeeded", "(Lnet/minecraft/client/player/LocalPlayer;)V");
            mod = true;
         }
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick != null) {
            AsmUtils.injectBeforeInvoke(tick, "net/minecraft/client/player/AbstractClientPlayer", "tick", "()V", 0, () -> {
               InsnList il = new InsnList();
               LabelNode cont = new LabelNode();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeLocalPlayerSuperTick", "()Z", false));
               il.add(new JumpInsnNode(IFEQ, cont));
               il.add(new InsnNode(POP)); // pop `this` receiver already pushed for super.tick()
               il.add(new InsnNode(RETURN));
               il.add(cont);
               return il;
            });
            mod = true;
         }
         MethodNode move = AsmUtils.findMethod(cn, "move", "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V");
         if (move != null) {
            AsmUtils.injectBeforeInvoke(move, "net/minecraft/client/player/AbstractClientPlayer", "move", "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", 0, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onLocalPlayerMove", "(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(move, "net/minecraft/client/player/AbstractClientPlayer", "move", "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", 0, () -> {
               InsnList il = new InsnList();
               LabelNode cont = new LabelNode();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "wasLastMoveCancelled", "()Z", false));
               il.add(new JumpInsnNode(IFEQ, cont));
               il.add(new InsnNode(RETURN));
               il.add(cont);
               return il;
            });
            mod = true;
         }
         MethodNode modIn = AsmUtils.findMethod(cn, "modifyInput", "(Lnet/minecraft/world/phys/Vec2;)Lnet/minecraft/world/phys/Vec2;");
         if (modIn != null) {
            AsmUtils.injectAfterInvoke(modIn, "net/minecraft/client/player/LocalPlayer", "isUsingItem", "()Z", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyIsUsingItemInModifyInput", "(Z)Z", false));
               return il;
            });
            mod = true;
         }
         MethodNode pick = AsmUtils.findMethod(cn, "pick", "(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;");
         if (pick != null) {
            AsmUtils.redirectInvoke(pick, "net/minecraft/world/entity/Entity", "pick", "(DFZ)Lnet/minecraft/world/phys/HitResult;", -1,
               HOOKS, "redirectPick", "(Lnet/minecraft/world/entity/Entity;DFZ)Lnet/minecraft/world/phys/HitResult;");
            mod = true;
         }
         return mod;
      });

      // 2. RemotePlayer
      engine.register("net/minecraft/client/player/RemotePlayer", cn -> {
         boolean mod = false;
         MethodNode init = AsmUtils.findMethod(cn, "<init>", "(Lnet/minecraft/client/multiplayer/ClientLevel;Lcom/mojang/authlib/GameProfile;)V");
         if (init != null) {
            AsmUtils.injectBeforeReturns(init, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRemotePlayerInit", "(Lnet/minecraft/client/player/RemotePlayer;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode ai = AsmUtils.findMethod(cn, "aiStep", "()V");
         if (ai != null) {
            for (AbstractInsnNode insn : ai.instructions) {
               if (insn.getOpcode() == GETFIELD && insn instanceof FieldInsnNode fin && fin.name.equals("lerpHeadSteps")) {
                  InsnList il = new InsnList();
                  il.add(new VarInsnNode(ALOAD, 0));
                  il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRemotePlayerInterpolateBbox", "(Lnet/minecraft/client/player/RemotePlayer;)V", false));
                  ai.instructions.insertBefore(fin, il);
                  mod = true;
                  break;
               }
            }
         }
         return mod;
      });

      // 3. Entity
      engine.register("net/minecraft/world/entity/Entity", cn -> {
         boolean mod = false;
         MethodNode mi = AsmUtils.findMethod(cn, "moveOrInterpolateTo", "(Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;)V");
         if (mi != null) {
            AsmUtils.injectBeforeReturns(mi, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEntityMoveOrInterpolateTo", "(Lnet/minecraft/world/entity/Entity;Ljava/util/Optional;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode st = AsmUtils.findMethod(cn, "snapTo", "(DDDFF)V");
         if (st != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEntitySnapTo", "(Lnet/minecraft/world/entity/Entity;)V", false));
            AsmUtils.injectHead(st, head);
            mod = true;
         }
         MethodNode glow = AsmUtils.findMethod(cn, "isCurrentlyGlowing", "()Z");
         if (glow != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldForceGlow", "(Lnet/minecraft/world/entity/Entity;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(ICONST_1));
            head.add(new InsnNode(IRETURN));
            head.add(cont);
            AsmUtils.injectHead(glow, head);
            mod = true;
         }
         MethodNode gtc = AsmUtils.findMethod(cn, "getTeamColor", "()I");
         if (gtc != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "overrideGlowColor", "(Lnet/minecraft/world/entity/Entity;)Ljava/lang/Integer;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Integer", "intValue", "()I", false));
            head.add(new InsnNode(IRETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(gtc, head);
            mod = true;
         }
         MethodNode move = AsmUtils.findMethod(cn, "move", "(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V");
         if (move != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEntityMoveHead", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(move, head);
            AsmUtils.redirectInvoke(move, "net/minecraft/world/entity/Entity", "isLocalInstanceAuthoritative", "()Z", -1,
               HOOKS, "redirectIsLocalInstanceAuthoritative", "(Lnet/minecraft/world/entity/Entity;)Z");
            mod = true;
         }
         MethodNode bbox = AsmUtils.findMethod(cn, "getBoundingBox", "()Lnet/minecraft/world/phys/AABB;");
         if (bbox != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "overrideGetBoundingBox", "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/AABB;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new InsnNode(ARETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(bbox, head);
            mod = true;
         }
         MethodNode mr = AsmUtils.findMethod(cn, "moveRelative", "(FLnet/minecraft/world/phys/Vec3;)V");
         if (mr != null) {
            for (MethodInsnNode min : AsmUtils.findInvokes(mr, "net/minecraft/world/entity/Entity", "getInputVector", "(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;")) {
               int vSlot = mr.maxLocals + 10;
               int sSlot = mr.maxLocals + 11;
               int ySlot = mr.maxLocals + 12;
               InsnList pre = new InsnList();
               pre.add(new VarInsnNode(FSTORE, ySlot));
               pre.add(new VarInsnNode(FSTORE, sSlot));
               pre.add(new VarInsnNode(ASTORE, vSlot));
               pre.add(new VarInsnNode(ALOAD, 0));
               pre.add(new VarInsnNode(ALOAD, vSlot));
               pre.add(new VarInsnNode(FLOAD, sSlot));
               pre.add(new VarInsnNode(FLOAD, ySlot));
               mr.instructions.insertBefore(min, pre);
               mr.instructions.set(min, new MethodInsnNode(INVOKESTATIC, HOOKS, "redirectGetInputVector",
                  "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;", false));
            }
            AsmUtils.injectBeforeReturns(mr, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMoveRelativeTail", "()V", false));
               return il;
            });
            mod = true;
         }
         MethodNode push = AsmUtils.findMethod(cn, "push", "(Lnet/minecraft/world/entity/Entity;)V");
         if (push != null) {
            for (MethodInsnNode min : AsmUtils.findInvokes(push, "net/minecraft/world/entity/Entity", "push", "(DDD)V")) {
               InsnList pre = new InsnList();
               pre.add(new VarInsnNode(ALOAD, 1));
               push.instructions.insertBefore(min, pre);
               push.instructions.set(min, new MethodInsnNode(INVOKESTATIC, HOOKS, "wrapEntityPush",
                  "(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/world/entity/Entity;)V", false));
            }
            mod = true;
         }
         return mod;
      });

      // 4. LivingEntity
      engine.register("net/minecraft/world/entity/LivingEntity", cn -> {
         boolean mod = false;
         MethodNode swing = AsmUtils.findMethod(cn, "getCurrentSwingDuration", "()I");
         if (swing != null) {
            AsmUtils.injectBeforeReturns(swing, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetSwingDurationReturn", "(Lnet/minecraft/world/entity/LivingEntity;I)I", false));
               return il;
            });
            mod = true;
         }
         MethodNode jump = AsmUtils.findMethod(cn, "jumpFromGround", "()V");
         if (jump != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onJumpFromGroundHead", "(Lnet/minecraft/world/entity/LivingEntity;)V", false));
            AsmUtils.injectHead(jump, head);
            AsmUtils.injectAfterInvoke(jump, "net/minecraft/world/entity/LivingEntity", "getYRot", "()F", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyJumpYaw", "(Lnet/minecraft/world/entity/LivingEntity;F)F", false));
               return il;
            });
            mod = true;
         }
         MethodNode glide = AsmUtils.findMethod(cn, "updateFallFlyingMovement", "(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;");
         if (glide != null) {
            AsmUtils.injectAfterInvoke(glide, "net/minecraft/world/entity/LivingEntity", "getXRot", "()F", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyGlidingPitch", "(Lnet/minecraft/world/entity/LivingEntity;F)F", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(glide, "net/minecraft/world/entity/LivingEntity", "getLookAngle", "()Lnet/minecraft/world/phys/Vec3;", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyGlidingDirection", "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", false));
               return il;
            });
            mod = true;
         }
         MethodNode aiStep = AsmUtils.findMethod(cn, "aiStep", "()V");
         if (aiStep != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onLivingAiStepHead", "(Lnet/minecraft/world/entity/LivingEntity;)V", false));
            AsmUtils.injectHead(aiStep, head);
            mod = true;
         }
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick != null) {
            AsmUtils.injectAfterInvoke(tick, "net/minecraft/world/entity/LivingEntity", "getYRot", "()F", 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyLivingYaw", "(Lnet/minecraft/world/entity/LivingEntity;F)F", false));
               return il;
            });
            mod = true;
         }
         MethodNode headTurn = AsmUtils.findMethod(cn, "tickHeadTurn", "(F)V");
         if (headTurn != null) {
            AsmUtils.injectAfterInvoke(headTurn, "net/minecraft/world/entity/LivingEntity", "getYRot", "()F", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyLivingYaw", "(Lnet/minecraft/world/entity/LivingEntity;F)F", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 5. Player
      engine.register("net/minecraft/world/entity/player/Player", cn -> {
         boolean mod = false;
         MethodNode delay = AsmUtils.findMethod(cn, "getCurrentItemAttackStrengthDelay", "()F");
         if (delay != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "isOldHittingEnabled", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(FCONST_1));
            head.add(new InsnNode(FRETURN));
            head.add(cont);
            AsmUtils.injectHead(delay, head);
            mod = true;
         }
         MethodNode scale = AsmUtils.findMethod(cn, "getAttackStrengthScale", "(F)F");
         if (scale != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "isOldHittingEnabled", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(FCONST_1));
            head.add(new InsnNode(FRETURN));
            head.add(cont);
            AsmUtils.injectHead(scale, head);
            mod = true;
         }
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onPlayerTickHead", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(tick, head);
            mod = true;
         }
         MethodNode kb = AsmUtils.findMethod(cn, "causeExtraKnockback", "(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;)V");
         if (kb != null) {
            AsmUtils.injectAfterInvoke(kb, "net/minecraft/world/entity/player/Player", "getYRot", "()F", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyAttackYaw", "(Lnet/minecraft/world/entity/player/Player;F)F", false));
               return il;
            });
            AsmUtils.redirectInvoke(kb, "net/minecraft/world/entity/player/Player", "setDeltaMovement", "(Lnet/minecraft/world/phys/Vec3;)V", -1,
               HOOKS, "wrapAttackSetDeltaMovement", "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/Vec3;)V");
            AsmUtils.redirectInvoke(kb, "net/minecraft/world/entity/player/Player", "setSprinting", "(Z)V", -1,
               HOOKS, "wrapAttackSetSprinting", "(Lnet/minecraft/world/entity/player/Player;Z)V");
            mod = true;
         }
         return mod;
      });

      // 6. AbstractClientPlayer
      engine.register("net/minecraft/client/player/AbstractClientPlayer", cn -> {
         MethodNode fov = AsmUtils.findMethod(cn, "getFieldOfViewModifier", "(ZF)F");
         if (fov == null) return false;
         AsmUtils.injectBeforeReturns(fov, () -> {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetFovModifierReturn", "(F)F", false));
            return il;
         });
         return true;
      });

      // 7. PlayerInfo
      engine.register("net/minecraft/client/multiplayer/PlayerInfo", cn -> {
         boolean mod = false;
         MethodNode gs = AsmUtils.findMethod(cn, "getSkin", "()Lnet/minecraft/world/entity/player/PlayerSkin;");
         if (gs != null) {
            AsmUtils.injectBeforeReturns(gs, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetSkinReturn", "(Lnet/minecraft/client/multiplayer/PlayerInfo;Lnet/minecraft/world/entity/player/PlayerSkin;)Lnet/minecraft/world/entity/player/PlayerSkin;", false));
               return il;
            });
            mod = true;
         }
         MethodNode csl = AsmUtils.findMethod(cn, "createSkinLookup", "(Lcom/mojang/authlib/GameProfile;)Ljava/util/function/Supplier;");
         if (csl != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCreateSkinLookupHead", "(Lcom/mojang/authlib/GameProfile;)Ljava/util/function/Supplier;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new InsnNode(ARETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(csl, head);
            mod = true;
         }
         return mod;
      });

      // 8. WebBlock
      engine.register("net/minecraft/world/level/block/WebBlock", cn -> {
         MethodNode ei = AsmUtils.findMethod(cn, "entityInside",
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/InsideBlockEffectApplier;Z)V");
         if (ei == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new VarInsnNode(ALOAD, 3));
         head.add(new VarInsnNode(ALOAD, 4));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onWebEntityInsideHead",
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(ei, head);
         return true;
      });

      // 9. Item
      engine.register("net/minecraft/world/item/Item", cn -> {
         MethodNode hit = AsmUtils.findMethod(cn, "getPlayerPOVHitResult",
            "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;");
         if (hit == null) return false;
         AsmUtils.injectAfterInvoke(hit, "net/minecraft/world/entity/player/Player", "getYRot", "()F", -1, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyItemRaycastYaw", "(FLnet/minecraft/world/entity/player/Player;)F", false));
            return il;
         });
         AsmUtils.injectAfterInvoke(hit, "net/minecraft/world/entity/player/Player", "getXRot", "()F", -1, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyItemRaycastPitch", "(FLnet/minecraft/world/entity/player/Player;)F", false));
            return il;
         });
         return true;
      });

      // 10. ChestBlockEntity
      engine.register("net/minecraft/world/level/block/entity/ChestBlockEntity", cn -> {
         MethodNode so = AsmUtils.findMethod(cn, "startOpen", "(Lnet/minecraft/world/entity/ContainerUser;)V");
         if (so == null) return false;
         InsnList head = new InsnList();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onChestStartOpenHead",
            "(Lnet/minecraft/world/level/block/entity/ChestBlockEntity;Lnet/minecraft/world/entity/ContainerUser;)V", false));
         AsmUtils.injectHead(so, head);
         return true;
      });
   }
}
