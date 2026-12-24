package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class RenderPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/RenderHooks";
   private static final String LAYERS = "dev/southside/render/GuiLayers";

   private RenderPatches() {
   }

   private static InsnList call(String name, String desc) {
      return call(HOOKS, name, desc);
   }

   private static InsnList call(String owner, String name, String desc) {
      InsnList il = new InsnList();
      il.add(new MethodInsnNode(INVOKESTATIC, owner, name, desc, false));
      return il;
   }

   private static void cancelIf(MethodNode method, String hook) {
      InsnList head = call(hook, "()Z");
      LabelNode cont = new LabelNode();
      head.add(new JumpInsnNode(IFEQ, cont));
      head.add(new InsnNode(RETURN));
      head.add(cont);
      AsmUtils.injectHead(method, head);
   }

   private static void replaceCloudStatus(MethodNode method, int slot) {
      InsnList head = new InsnList();
      head.add(new VarInsnNode(ALOAD, 0));
      head.add(new VarInsnNode(ALOAD, slot));
      head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "applyBrokenCloudMode",
         "(Lnet/minecraft/client/renderer/CloudRenderer;Lnet/minecraft/client/CloudStatus;)Lnet/minecraft/client/CloudStatus;", false));
      head.add(new VarInsnNode(ASTORE, slot));
      AsmUtils.injectHead(method, head);
   }

   public static void register(PatchEngine engine) {
      // The client draws with raw OpenGL, so the game must not pick the Vulkan backend.
      engine.register("net/minecraft/client/PreferredGraphicsApi", cn -> {
         MethodNode backends = AsmUtils.findMethod(cn, "getBackendsToTry", "()[Lcom/mojang/renderpearl/api/device/GpuBackend;");
         if (backends == null) {
            return false;
         }
         String glBackend = "com/mojang/renderpearl/backend/opengl/GlBackend";
         InsnList il = new InsnList();
         il.add(new InsnNode(ICONST_1));
         il.add(new TypeInsnNode(ANEWARRAY, "com/mojang/renderpearl/api/device/GpuBackend"));
         il.add(new InsnNode(DUP));
         il.add(new InsnNode(ICONST_0));
         il.add(new TypeInsnNode(NEW, glBackend));
         il.add(new InsnNode(DUP));
         il.add(new MethodInsnNode(INVOKESPECIAL, glBackend, "<init>", "()V", false));
         il.add(new InsnNode(AASTORE));
         il.add(new InsnNode(ARETURN));
         backends.instructions = il;
         backends.tryCatchBlocks.clear();
         backends.localVariables = null;
         return true;
      });

      engine.register("net/minecraft/client/renderer/GameRenderer", cn -> {
         boolean mod = false;
         MethodNode render = AsmUtils.findMethod(cn, "render", "()V");
         if (render != null) {
            AsmUtils.injectBeforeInvoke(render, "net/minecraft/client/renderer/fog/FogRenderer", "endFrame", "()V", -1,
               () -> call("blurWorld", "()V"));
            String guiRenderer = "net/minecraft/client/gui/render/GuiRenderer";
            AsmUtils.injectBeforeInvoke(render, guiRenderer, "render", "()V", -1,
               () -> call(LAYERS, "renderBelowGui", "()V"));
            AsmUtils.injectAfterInvoke(render, guiRenderer, "render", "()V", -1,
               () -> call(LAYERS, "renderAboveGui", "()V"));
            mod = true;
         }

         MethodNode update = AsmUtils.findMethod(cn, "update", "(Lnet/minecraft/client/DeltaTracker;)V");
         if (update != null) {
            AsmUtils.injectBeforeReturns(update, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new FieldInsnNode(GETFIELD, "net/minecraft/client/renderer/GameRenderer", "requestedPostEffects", "Ljava/util/List;"));
               il.add(new MethodInsnNode(INVOKESTATIC, "cc/polyfrost/oneconfig/internal/gui/impl/BlurHandlerImpl", "requestPostEffect", "(Ljava/util/List;)V", false));
               return il;
            });
            AsmUtils.requireDeclaredField(cn, "requestedPostEffects", "Ljava/util/List;");
            mod = true;
         }

         for (String name : new String[]{"resetData", "close"}) {
            MethodNode m = AsmUtils.findMethod(cn, name, "()V");
            if (m != null) {
               AsmUtils.injectHead(m, call("releaseMotionBlur", "()V"));
               mod = true;
            }
         }

         MethodNode rl = AsmUtils.findMethod(cn, "renderLevel", "()V");
         if (rl != null) {
            AsmUtils.redirectInvoke(rl, "java/lang/Math", "max", "(FF)F", 0, HOOKS, "suppressNausea", "(FF)F");
            AsmUtils.redirectInvoke(rl, "net/minecraft/client/renderer/ProjectionMatrixBuffer", "getBuffer",
               "(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;", -1, HOOKS, "captureProjection",
               "(Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;");
            String levelRender = "(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V";
            AsmUtils.injectBeforeInvoke(rl, "net/minecraft/client/renderer/LevelRenderer", "render", levelRender, -1,
               () -> call("beforeWorldRender", "()V"));
            AsmUtils.injectAfterInvoke(rl, "net/minecraft/client/renderer/LevelRenderer", "render", levelRender, -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "afterWorldRender", "(Lnet/minecraft/client/renderer/GameRenderer;)V", false));
               return il;
            });
            AsmUtils.injectBeforeInvoke(rl, "net/minecraft/client/renderer/GameRenderer", "render3dHud",
               "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/OptionsRenderState;Z)V",
               -1, () -> call("onBeforeRenderItemInHand", "()V"));
            mod = true;
         }

         MethodNode bh = AsmUtils.findMethod(cn, "bobHurt", "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V");
         if (bh != null) {
            cancelIf(bh, "shouldCancelBobHurt");
            mod = true;
         }
         return mod;
      });

      engine.register("net/minecraft/client/renderer/CloudRenderer", cn -> {
         boolean mod = false;
         MethodNode prepare = AsmUtils.findMethod(cn, "prepare", "(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V");
         if (prepare != null) {
            replaceCloudStatus(prepare, 2);
            mod = true;
         }
         MethodNode render = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/CloudStatus;Lcom/mojang/renderpearl/api/commands/RenderPass;)V");
         if (render != null) {
            replaceCloudStatus(render, 1);
            mod = true;
         }
         return mod;
      });

      engine.register("net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer", cn -> {
         String args = "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I";
         MethodNode r = AsmUtils.findMethod(cn, "submitArmWithItem", "(" + args + ")V");
         if (r == null) return false;
         int[] loads = {ALOAD, ALOAD, ALOAD, FLOAD, FLOAD, ALOAD, FLOAD, ALOAD, FLOAD, ALOAD, ALOAD, ILOAD};
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         for (int slot = 0; slot < loads.length; slot++) {
            head.add(new VarInsnNode(loads[slot], slot));
         }
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSubmitArmWithItemHead",
            "(Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;" + args + ")Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(r, head);
         return true;
      });

      engine.register("net/minecraft/client/player/FirstPersonHandsAndItems", cn -> {
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "(Lnet/minecraft/client/player/LocalPlayer;)V");
         if (tick == null) return false;
         AsmUtils.redirectInvoke(tick, "net/minecraft/client/player/LocalPlayer", "getMainHandItem", "()Lnet/minecraft/world/item/ItemStack;", -1,
            HOOKS, "redirectMainHandTick", "(Lnet/minecraft/client/player/LocalPlayer;)Lnet/minecraft/world/item/ItemStack;");
         AsmUtils.redirectInvoke(tick, "net/minecraft/client/player/LocalPlayer", "getOffhandItem", "()Lnet/minecraft/world/item/ItemStack;", -1,
            HOOKS, "redirectOffHandTick", "(Lnet/minecraft/client/player/LocalPlayer;)Lnet/minecraft/world/item/ItemStack;");
         return true;
      });

      engine.register("net/minecraft/client/Camera", cn -> {
         boolean mod = false;
         MethodNode frustum = AsmUtils.findMethod(cn, "prepareCullFrustum", "()V");
         if (frustum != null) {
            AsmUtils.injectBeforeReturns(frustum, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "captureCullFrustum", "(Lnet/minecraft/client/Camera;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode align = AsmUtils.findMethod(cn, "alignWithEntity", "(F)V");
         if (align != null) {
            java.util.function.Supplier<InsnList> updateCall = () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "updateMotionCamera", "(Lnet/minecraft/client/Camera;)V", false));
               return il;
            };
            AsmUtils.injectAfterInvoke(align, "net/minecraft/client/Camera", "setPosition", "(DDD)V", -1, updateCall);
            AsmUtils.injectAfterInvoke(align, "net/minecraft/client/Camera", "setPosition", "(Lnet/minecraft/world/phys/Vec3;)V", -1, updateCall);
            AsmUtils.injectBeforeInvoke(align, "net/minecraft/client/Camera", "getMaxZoom", "(F)F", -1,
               () -> call("applyMotionDistance", "(F)F"));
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

      engine.register("net/minecraft/client/renderer/entity/EntityRenderDispatcher", cn -> {
         MethodNode sub = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V");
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
            "(Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(sub, head);
         return true;
      });

      engine.register("net/minecraft/client/renderer/entity/EntityRenderer", cn -> {
         boolean mod = false;
         MethodNode snt = AsmUtils.findMethod(cn, "submitNameDisplay",
            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V");
         if (snt != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new VarInsnNode(ALOAD, 3));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSubmitNameTagHead", "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)Z", false));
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
         return mod;
      });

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

      engine.register("net/minecraft/client/renderer/entity/ItemEntityRenderer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V");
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

      engine.register("net/minecraft/client/renderer/entity/FishingHookRenderer", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "submit",
            "(Lnet/minecraft/client/renderer/entity/state/FishingHookRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V");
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

      engine.register("net/minecraft/client/resources/model/cuboid/ItemTransform", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "apply", "(ZLcom/mojang/blaze3d/vertex/PoseStack$Pose;)V");
         if (m == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ILOAD, 1));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onItemTransformApplyHead", "(Lnet/minecraft/client/resources/model/cuboid/ItemTransform;Z)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(m, head);
         return true;
      });

      engine.register("net/minecraft/client/gui/components/BossHealthOverlay", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "extractRenderState", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V");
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

      engine.register("net/minecraft/client/renderer/LightmapRenderStateExtractor", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "extract", "(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V");
         if (m == null) return false;
         AsmUtils.injectBeforeReturns(m, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "modifyLightmap", "(Lnet/minecraft/client/renderer/state/LightmapRenderState;)V", false));
            return il;
         });
         return true;
      });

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
