package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class RenderPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/RenderHooks";

   private RenderPatches() {
   }

   public static void register(PatchEngine engine) {
      // 1. GameRenderer
      engine.register("net/minecraft/client/renderer/GameRenderer", cn -> {
         boolean mod = false;
         MethodNode render = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/DeltaTracker;Z)V");
         if (render != null) {
            AsmUtils.injectBeforeInvoke(render, "net/minecraft/client/renderer/fog/FogRenderer", "endFrame", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "blurWorld", "()V", false));
               return il;
            });
            AsmUtils.injectBeforeInvoke(render, "net/minecraft/client/Minecraft", "getOverlay", "()Lnet/minecraft/client/gui/screens/Overlay;", 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "renderScreenOverlays", "(Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/DeltaTracker;)V", false));
               return il;
            });
            mod = true;
         }

         for (String name : new String[]{"resetData", "close"}) {
            MethodNode m = AsmUtils.findMethod(cn, name, "()V");
            if (m != null) {
               InsnList head = new InsnList();
               head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "releaseMotionBlur", "()V", false));
               AsmUtils.injectHead(m, head);
               mod = true;
            }
         }

         MethodNode rl = AsmUtils.findMethod(cn, "renderLevel", "(Lnet/minecraft/client/DeltaTracker;)V");
         if (rl != null) {
            AsmUtils.redirectInvoke(rl, "net/minecraft/util/Mth", "lerp", "(FFF)F", -1,
               HOOKS, "suppressNauseaLerp", "(FFF)F");
            AsmUtils.redirectInvoke(rl, "net/minecraft/client/renderer/LevelRenderer", "renderLevel",
               "(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V",
               -1, HOOKS, "captureWorldRenderMatrix",
               "(Lnet/minecraft/client/renderer/LevelRenderer;Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V");

            // Inject renderWorldOverlays right before popPush("hand")
            for (MethodInsnNode min : AsmUtils.findInvokes(rl, "net/minecraft/util/profiling/ProfilerFiller", "popPush", "(Ljava/lang/String;)V")) {
               AbstractInsnNode prev = min.getPrevious();
               if (prev instanceof LdcInsnNode ldc && "hand".equals(ldc.cst)) {
                  InsnList il = new InsnList();
                  il.add(new VarInsnNode(ALOAD, 0));
                  il.add(new VarInsnNode(ALOAD, 1));
                  il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "renderWorldOverlays", "(Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/DeltaTracker;)V", false));
                  rl.instructions.insertBefore(ldc, il);
                  break;
               }
            }
            AsmUtils.injectBeforeInvoke(rl, "net/minecraft/client/renderer/GameRenderer", "renderItemInHand", "(FZLorg/joml/Matrix4f;)V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onBeforeRenderItemInHand", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode bh = AsmUtils.findMethod(cn, "bobHurt", "(Lcom/mojang/blaze3d/vertex/PoseStack;F)V");
         if (bh != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelBobHurt", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(bh, head);
            mod = true;
         }
         return mod;
      });

      // 2. LevelRenderer
      engine.register("net/minecraft/client/renderer/LevelRenderer", cn -> {
         boolean mod = false;
         MethodNode pcf = AsmUtils.findMethod(cn, "prepareCullFrustum", "(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/client/renderer/culling/Frustum;");
         if (pcf != null) {
            AsmUtils.injectBeforeReturns(pcf, () -> {
               InsnList il = new InsnList();
               il.add(new InsnNode(DUP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "captureCullFrustum", "(Lnet/minecraft/client/renderer/culling/Frustum;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode rl = AsmUtils.findMethod(cn, "renderLevel",
            "(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V");
         if (rl != null) {
            AsmUtils.injectAfterInvoke(rl, "net/minecraft/client/Options", "getCloudsType", "()Lnet/minecraft/client/CloudStatus;", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "applyBrokenCloudMode", "(Lnet/minecraft/client/renderer/LevelRenderer;Lnet/minecraft/client/CloudStatus;)Lnet/minecraft/client/CloudStatus;", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 3. ItemInHandRenderer
      engine.register("net/minecraft/client/renderer/ItemInHandRenderer", cn -> {
         boolean mod = false;
         MethodNode r = AsmUtils.findMethod(cn, "renderArmWithItem",
            "(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V");
         if (r != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(FLOAD, 2));
            head.add(new VarInsnNode(FLOAD, 3));
            head.add(new VarInsnNode(ALOAD, 4));
            head.add(new VarInsnNode(FLOAD, 5));
            head.add(new VarInsnNode(ALOAD, 6));
            head.add(new VarInsnNode(FLOAD, 7));
            head.add(new VarInsnNode(ALOAD, 8));
            head.add(new VarInsnNode(ALOAD, 9));
            head.add(new VarInsnNode(ILOAD, 10));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRenderArmWithItemHead",
               "(Lnet/minecraft/client/renderer/ItemInHandRenderer;Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(r, head);
            mod = true;
         }
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick != null) {
            AsmUtils.redirectInvoke(tick, "net/minecraft/client/player/LocalPlayer", "getMainHandItem", "()Lnet/minecraft/world/item/ItemStack;", -1,
               HOOKS, "redirectMainHandTick", "(Lnet/minecraft/client/player/LocalPlayer;)Lnet/minecraft/world/item/ItemStack;");
            AsmUtils.redirectInvoke(tick, "net/minecraft/client/player/LocalPlayer", "getOffhandItem", "()Lnet/minecraft/world/item/ItemStack;", -1,
               HOOKS, "redirectOffHandTick", "(Lnet/minecraft/client/player/LocalPlayer;)Lnet/minecraft/world/item/ItemStack;");
            mod = true;
         }
         return mod;
      });

      // 4. Camera
      engine.register("net/minecraft/client/Camera", cn -> {
         boolean mod = false;
         MethodNode setup = AsmUtils.findMethod(cn, "setup", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V");
         if (setup != null) {
            java.util.function.Supplier<InsnList> updateCall = () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new VarInsnNode(ALOAD, 2));
               il.add(new VarInsnNode(ILOAD, 3));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "updateMotionCamera", "(Lnet/minecraft/client/Camera;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Z)V", false));
               return il;
            };
            AsmUtils.injectAfterInvoke(setup, "net/minecraft/client/Camera", "setPosition", "(DDD)V", -1, updateCall);
            AsmUtils.injectAfterInvoke(setup, "net/minecraft/client/Camera", "setPosition", "(Lnet/minecraft/world/phys/Vec3;)V", -1, updateCall);
            AsmUtils.injectBeforeInvoke(setup, "net/minecraft/client/Camera", "getMaxZoom", "(F)F", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "applyMotionDistance", "(F)F", false));
               return il;
            });
            mod = true;
         }
         MethodNode reset = AsmUtils.findMethod(cn, "reset", "()V");
         if (reset != null) {
            AsmUtils.injectBeforeReturns(reset, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "resetMotionCamera", "(Lnet/minecraft/client/Camera;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode gmz = AsmUtils.findMethod(cn, "getMaxZoom", "(F)F");
         if (gmz != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(FLOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "overrideCameraMaxZoom", "(F)Ljava/lang/Float;", false));
            head.add(new InsnNode(DUP));
            head.add(new JumpInsnNode(IFNULL, cont));
            head.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Float", "floatValue", "()F", false));
            head.add(new InsnNode(FRETURN));
            head.add(cont);
            head.add(new InsnNode(POP));
            AsmUtils.injectHead(gmz, head);
            mod = true;
         }
         return mod;
      });

      // 5. EntityRenderDispatcher
      engine.register("net/minecraft/client/renderer/entity/EntityRenderDispatcher", cn -> {
         MethodNode sub = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V");
         if (sub == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new VarInsnNode(DLOAD, 3));
         head.add(new VarInsnNode(DLOAD, 5));
         head.add(new VarInsnNode(DLOAD, 7));
         head.add(new VarInsnNode(ALOAD, 9));
         head.add(new VarInsnNode(ALOAD, 10));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEntityDispatcherSubmitHead",
            "(Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(sub, head);
         return true;
      });

      // 6. EntityRenderer
      engine.register("net/minecraft/client/renderer/entity/EntityRenderer", cn -> {
         boolean mod = false;
         MethodNode snt = AsmUtils.findMethod(cn, "submitNameTag",
            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V");
         if (snt != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSubmitNameTagHead", "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(snt, head);
            mod = true;
         }
         MethodNode ers = AsmUtils.findMethod(cn, "extractRenderState", "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V");
         if (ers != null) {
            AsmUtils.injectBeforeReturns(ers, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new VarInsnNode(ALOAD, 2));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onExtractEntityRenderStateTail", "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)V", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 7. LivingEntityRenderer
      engine.register("net/minecraft/client/renderer/entity/LivingEntityRenderer", cn -> {
         MethodNode ers = AsmUtils.findMethod(cn, "extractRenderState", "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V");
         if (ers == null) return false;
         AsmUtils.injectBeforeReturns(ers, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new VarInsnNode(ALOAD, 2));
            il.add(new VarInsnNode(FLOAD, 3));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onExtractLivingRenderStateTail",
               "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", false));
            return il;
         });
         return true;
      });

      // 8. AvatarRenderer
      engine.register("net/minecraft/client/renderer/entity/player/AvatarRenderer", cn -> {
         boolean mod = false;
         MethodNode sc = AsmUtils.findMethod(cn, "scale", "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V");
         if (sc != null) {
            AsmUtils.injectBeforeReturns(sc, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new VarInsnNode(ALOAD, 2));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAvatarScaleReturn", "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode init = AsmUtils.findMethod(cn, "<init>", "(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;Z)V");
         if (init != null) {
            AsmUtils.injectBeforeReturns(init, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAvatarRendererInitReturn", "(Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode snt = AsmUtils.findMethod(cn, "submitNameTag",
            "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V");
         if (snt != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelAvatarNameTag", "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(snt, head);
            mod = true;
         }
         return mod;
      });

      // 9. HumanoidArmorLayer
      engine.register("net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "renderArmorPiece",
            "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelArmor", "()Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 10. ItemEntityRenderer
      engine.register("net/minecraft/client/renderer/entity/ItemEntityRenderer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new VarInsnNode(ALOAD, 3));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onItemEntitySubmitHead",
            "(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 11. FishingHookRenderer
      engine.register("net/minecraft/client/renderer/entity/FishingHookRenderer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelFishingHook", "()Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 12. PlayerModel
      engine.register("net/minecraft/client/model/player/PlayerModel", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "setupAnim", "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V");
         if (m == null) return false;
         AsmUtils.injectBeforeReturns(m, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 0));
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onPlayerModelSetupAnimTail",
               "(Lnet/minecraft/client/model/player/PlayerModel;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", false));
            return il;
         });
         return true;
      });

      // 13. ItemTransform
      engine.register("net/minecraft/client/renderer/block/model/ItemTransform", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "apply", "(ZLcom/mojang/blaze3d/vertex/PoseStack$Pose;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ILOAD, 1));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onItemTransformApplyHead", "(Lnet/minecraft/client/renderer/block/model/ItemTransform;Z)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 14. BossHealthOverlay
      engine.register("net/minecraft/client/gui/components/BossHealthOverlay", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/gui/GuiGraphics;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelBossBar", "()Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 15. LightTexture
      engine.register("net/minecraft/client/renderer/LightTexture", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "updateLightTexture", "(F)V");
         if (m == null) return false;
         return AsmUtils.injectAfterInvoke(m, "java/lang/Double", "floatValue", "()F", 1, () -> {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyLightGamma", "(F)F", false));
            return il;
         }) > 0;
      });

      // 16. MobEffectFogEnvironment
      engine.register("net/minecraft/client/renderer/fog/environment/MobEffectFogEnvironment", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "isApplicable", "(Lnet/minecraft/world/level/material/FogType;Lnet/minecraft/world/entity/Entity;)Z");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelBlindnessFog", "()Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(ICONST_0));
         head.add(new InsnNode(IRETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 17. Biome
      engine.register("net/minecraft/world/level/biome/Biome", cn -> {
         boolean mod = false;
         MethodNode gp = AsmUtils.findMethod(cn, "getPrecipitationAt", "(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;");
         if (gp != null) {
            AsmUtils.injectBeforeReturns(gp, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyBiomePrecipitation", "(Lnet/minecraft/world/level/biome/Biome$Precipitation;)Lnet/minecraft/world/level/biome/Biome$Precipitation;", false));
               return il;
            });
            mod = true;
         }
         MethodNode hp = AsmUtils.findMethod(cn, "hasPrecipitation", "()Z");
         if (hp != null) {
            AsmUtils.injectBeforeReturns(hp, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyBiomeHasPrecipitation", "(Z)Z", false));
               return il;
            });
            mod = true;
         }
         MethodNode we = AsmUtils.findMethod(cn, "warmEnoughToRain", "(Lnet/minecraft/core/BlockPos;I)Z");
         if (we != null) {
            AsmUtils.injectBeforeReturns(we, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyBiomeWarmEnough", "(Z)Z", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 18. ParticleEngine
      engine.register("net/minecraft/client/particle/ParticleEngine", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "add", "(Lnet/minecraft/client/particle/Particle;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelParticle", "(Lnet/minecraft/client/particle/Particle;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 19. CloudRenderer
      engine.register("net/minecraft/client/renderer/CloudRenderer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "buildMesh", "(Lnet/minecraft/client/renderer/CloudRenderer$RelativeCameraPos;Ljava/nio/ByteBuffer;IIZI)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new VarInsnNode(ILOAD, 3));
         head.add(new VarInsnNode(ILOAD, 4));
         head.add(new VarInsnNode(ILOAD, 5));
         head.add(new VarInsnNode(ILOAD, 6));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCloudBuildMeshHead", "(Lnet/minecraft/client/renderer/CloudRenderer;Ljava/nio/ByteBuffer;IIZI)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      // 20. Language
      engine.register("net/minecraft/locale/Language", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "getVisualOrder", "(Ljava/util/List;)Ljava/util/List;");
         if (m == null) return false;
         AsmUtils.injectBeforeReturns(m, () -> {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "wrapLanguageVisualOrderList", "(Ljava/util/List;)Ljava/util/List;", false));
            return il;
         });
         return true;
      });

      // 21. ClientLanguage
      engine.register("net/minecraft/client/resources/language/ClientLanguage", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "getVisualOrder", "(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;");
         if (m == null) return false;
         AsmUtils.injectBeforeReturns(m, () -> {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "wrapClientLanguageVisualOrder", "(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/util/FormattedCharSequence;", false));
            return il;
         });
         return true;
      });
   }
}
