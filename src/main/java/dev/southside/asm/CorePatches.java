package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class CorePatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/CoreHooks";

   private CorePatches() {
   }

   public static void register(PatchEngine engine) {
      // 1. net.minecraft.client.Minecraft
      engine.register("net/minecraft/client/Minecraft", cn -> {
         boolean mod = false;

         MethodNode init = AsmUtils.findMethod(cn, "<init>", "(Lnet/minecraft/client/main/GameConfig;)V");
         if (init != null) {
            AsmUtils.injectBeforeReturns(init, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMinecraftInitTail", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode runTick = AsmUtils.findMethod(cn, "runTick", "(Z)V");
         if (runTick != null) {
            InsnList head = new InsnList();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRunTickHead", "()V", false));
            AsmUtils.injectHead(runTick, head);

            AsmUtils.injectBeforeInvoke(runTick, "net/minecraft/client/Minecraft", "runAllTasks", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeRenderTaskRun", "()V", false));
               return il;
            });
            AsmUtils.injectBeforeInvoke(runTick, "net/minecraft/client/renderer/GameRenderer", "render", "(Lnet/minecraft/client/DeltaTracker;Z)V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeGameRendererRender", "(Lnet/minecraft/client/Minecraft;)V", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(runTick, "net/minecraft/client/renderer/GameRenderer", "render", "(Lnet/minecraft/client/DeltaTracker;Z)V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "afterGameRendererRender", "(Lnet/minecraft/client/Minecraft;)V", false));
               return il;
            });
            AsmUtils.injectBeforeInvoke(runTick, "com/mojang/blaze3d/pipeline/RenderTarget", "blitToScreen", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeFramebufferDraw", "()V", false));
               return il;
            });
            AsmUtils.injectAfterInvoke(runTick, "com/mojang/blaze3d/pipeline/RenderTarget", "blitToScreen", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "afterFramebufferDraw", "()V", false));
               return il;
            });
            AsmUtils.injectBeforeReturns(runTick, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRunTickReturn", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick != null) {
            InsnList head = new InsnList();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTickHead", "()V", false));
            AsmUtils.injectHead(tick, head);

            AsmUtils.injectBeforeInvoke(tick, "net/minecraft/client/renderer/GameRenderer", "pick", "(F)V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforePick", "()V", false));
               return il;
            });
            AsmUtils.injectBeforeInvoke(tick, "net/minecraft/client/Minecraft", "handleKeybinds", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeHandleKeybinds", "()V", false));
               return il;
            });
            AsmUtils.redirectInvoke(tick, "net/minecraft/client/Minecraft", "handleKeybinds", "()V", -1,
               HOOKS, "noopHandleKeybinds", "(Lnet/minecraft/client/Minecraft;)V");
            AsmUtils.injectBeforeInvoke(tick, "net/minecraft/client/sounds/MusicManager", "tick", "()V", -1, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMusicTick", "()V", false));
               return il;
            });
            AsmUtils.injectBeforeReturns(tick, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onTickTail", "()V", false));
               return il;
            });
            mod = true;
         }

         MethodNode startUse = AsmUtils.findMethod(cn, "startUseItem", "()V");
         if (startUse != null) {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onStartUseItem", "()V", false));
            il.add(new InsnNode(RETURN));
            startUse.instructions.clear();
            startUse.tryCatchBlocks.clear();
            if (startUse.localVariables != null) startUse.localVariables.clear();
            startUse.instructions.add(il);
            mod = true;
         }

         MethodNode handleKeybinds = AsmUtils.findMethod(cn, "handleKeybinds", "()V");
         if (handleKeybinds != null) {
            AsmUtils.injectBeforeInvoke(handleKeybinds, "net/minecraft/client/player/LocalPlayer", "isUsingItem", "()Z", 0, () -> {
               InsnList il = new InsnList();
               LabelNode cont = new LabelNode();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeIsUsingItemInKeybinds", "()Z", false));
               il.add(new JumpInsnNode(IFEQ, cont));
               il.add(new InsnNode(POP)); // pop LocalPlayer receiver already pushed for isUsingItem()
               il.add(new InsnNode(RETURN));
               il.add(cont);
               return il;
            });
            AsmUtils.injectAfterInvoke(handleKeybinds, "net/minecraft/client/player/LocalPlayer", "isUsingItem", "()Z", 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "afterIsUsingItemInKeybinds", "(Lnet/minecraft/client/Minecraft;)V", false));
               return il;
            });
            mod = true;
         }

         MethodNode setScreen = AsmUtils.findMethod(cn, "setScreen", "(Lnet/minecraft/client/gui/screens/Screen;)V");
         if (setScreen != null) {
            // Inject before original returns first so early HEAD cancellation does not fire onSetScreenReturn
            AsmUtils.injectBeforeReturns(setScreen, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSetScreenReturn", "()V", false));
               return il;
            });

            AsmUtils.injectBeforeInvoke(setScreen, "net/neoforged/neoforge/client/ClientHooks", "clearGuiLayers", "(Lnet/minecraft/client/Minecraft;)V", 0, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "rewriteScreen", "(Lnet/minecraft/client/gui/screens/Screen;)Lnet/minecraft/client/gui/screens/Screen;", false));
               il.add(new VarInsnNode(ASTORE, 1));
               return il;
            });

            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSetScreenHead", "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(setScreen, head);
            mod = true;
         }

         MethodNode updateLevel = AsmUtils.findMethod(cn, "updateLevelInEngines", "(Lnet/minecraft/client/multiplayer/ClientLevel;)V");
         if (updateLevel != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSetWorldHead", "(Lnet/minecraft/client/multiplayer/ClientLevel;)V", false));
            AsmUtils.injectHead(updateLevel, head);
            mod = true;
         }

         MethodNode disconnect = AsmUtils.findMethod(cn, "disconnect", "(Lnet/minecraft/client/gui/screens/Screen;Z)V");
         if (disconnect != null) {
            InsnList head = new InsnList();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onDisconnectHead", "()V", false));
            AsmUtils.injectHead(disconnect, head);
            mod = true;
         }

         MethodNode close = AsmUtils.findMethod(cn, "close", "()V");
         if (close != null) {
            InsnList head = new InsnList();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCloseHead", "()V", false));
            AsmUtils.injectHead(close, head);
            mod = true;
         }

         MethodNode createTitle = AsmUtils.findMethod(cn, "createTitle", "()Ljava/lang/String;");
         if (createTitle != null) {
            InsnList il = new InsnList();
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "getWindowTitle", "()Ljava/lang/String;", false));
            il.add(new InsnNode(ARETURN));
            createTitle.instructions.clear();
            createTitle.tryCatchBlocks.clear();
            if (createTitle.localVariables != null) createTitle.localVariables.clear();
            createTitle.instructions.add(il);
            mod = true;
         }

         return mod;
      });

      // 2. ClientLevel
      engine.register("net/minecraft/client/multiplayer/ClientLevel", cn -> {
         boolean mod = false;
         MethodNode rem = AsmUtils.findMethod(cn, "removeEntity", "(ILnet/minecraft/world/entity/Entity$RemovalReason;)V");
         if (rem != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ILOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRemoveEntityHead", "(Lnet/minecraft/client/multiplayer/ClientLevel;ILnet/minecraft/world/entity/Entity$RemovalReason;)V", false));
            AsmUtils.injectHead(rem, head);
            mod = true;
         }
         MethodNode add = AsmUtils.findMethod(cn, "addEntity", "(Lnet/minecraft/world/entity/Entity;)V");
         if (add != null) {
            AsmUtils.injectBeforeReturns(add, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onAddEntityReturn", "(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/entity/Entity;)V", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 3. DeltaTracker$Timer
      engine.register("net/minecraft/client/DeltaTracker$Timer", cn -> {
         MethodNode adv = AsmUtils.findMethod(cn, "advanceGameTime", "(J)I");
         if (adv == null) return false;
         for (AbstractInsnNode insn : adv.instructions) {
            if (insn.getOpcode() == PUTFIELD && insn instanceof FieldInsnNode fin && fin.name.equals("lastMs")) {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "applyTimerSpeed", "(Lnet/minecraft/client/DeltaTracker$Timer;)V", false));
               adv.instructions.insert(fin, il);
               return true;
            }
         }
         return false;
      });

      // 6. KeyboardHandler
      engine.register("net/minecraft/client/KeyboardHandler", cn -> {
         boolean mod = false;
         MethodNode ct = AsmUtils.findMethod(cn, "charTyped", "(JLnet/minecraft/client/input/CharacterEvent;)V");
         if (ct != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(LLOAD, 1));
            head.add(new VarInsnNode(ALOAD, 3));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCharTypedHead", "(Lnet/minecraft/client/KeyboardHandler;JLnet/minecraft/client/input/CharacterEvent;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(ct, head);
            mod = true;
         }
         MethodNode kp = AsmUtils.findMethod(cn, "keyPress", "(JILnet/minecraft/client/input/KeyEvent;)V");
         if (kp != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(LLOAD, 1));
            head.add(new VarInsnNode(ILOAD, 3));
            head.add(new VarInsnNode(ALOAD, 4));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onKeyPressHead", "(Lnet/minecraft/client/KeyboardHandler;JILnet/minecraft/client/input/KeyEvent;)V", false));
            AsmUtils.injectHead(kp, head);
            mod = true;
         }
         return mod;
      });

      // 7. MouseHandler
      engine.register("net/minecraft/client/MouseHandler", cn -> {
         MethodNode onBtn = AsmUtils.findMethod(cn, "onButton", "(JLnet/minecraft/client/input/MouseButtonInfo;I)V");
         if (onBtn == null) return false;
         AsmUtils.injectBeforeReturns(onBtn, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 0));
            il.add(new VarInsnNode(LLOAD, 1));
            il.add(new VarInsnNode(ALOAD, 3));
            il.add(new VarInsnNode(ILOAD, 4));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMouseButtonTail", "(Lnet/minecraft/client/MouseHandler;JLnet/minecraft/client/input/MouseButtonInfo;I)V", false));
            return il;
         });
         return true;
      });

      // 8. KeyboardInput
      engine.register("net/minecraft/client/player/KeyboardInput", cn -> {
         MethodNode tick = AsmUtils.findMethod(cn, "tick", "()V");
         if (tick == null) return false;
         AsmUtils.injectBeforeReturns(tick, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 0));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onKeyboardInputTickTail", "(Lnet/minecraft/client/player/KeyboardInput;)V", false));
            return il;
         });
         return true;
      });

      // 9. ReloadableResourceManager (serves southside: & oneconfig: resources transparently in hot-inject mode)
      engine.register("net/minecraft/server/packs/resources/ReloadableResourceManager", cn -> {
         boolean mod = false;
         MethodNode getRes = AsmUtils.findMethod(cn, "getResource", "(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;");
         if (getRes != null) {
            AsmUtils.injectBeforeReturns(getRes, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetResource", "(Lnet/minecraft/resources/Identifier;Ljava/util/Optional;)Ljava/util/Optional;", false));
               return il;
            });
            mod = true;
         }
         MethodNode getStack = AsmUtils.findMethod(cn, "getResourceStack", "(Lnet/minecraft/resources/Identifier;)Ljava/util/List;");
         if (getStack != null) {
            AsmUtils.injectBeforeReturns(getStack, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new InsnNode(SWAP));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetResourceStack", "(Lnet/minecraft/resources/Identifier;Ljava/util/List;)Ljava/util/List;", false));
               return il;
            });
            mod = true;
         }
         MethodNode getNs = AsmUtils.findMethod(cn, "getNamespaces", "()Ljava/util/Set;");
         if (getNs != null) {
            AsmUtils.injectBeforeReturns(getNs, () -> {
               InsnList il = new InsnList();
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGetNamespaces", "(Ljava/util/Set;)Ljava/util/Set;", false));
               return il;
            });
            mod = true;
         }
         MethodNode createReload = AsmUtils.findMethod(cn, "createReload", "(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Ljava/util/List;)Lnet/minecraft/server/packs/resources/ReloadInstance;");
         if (createReload != null) {
            InsnList head = new InsnList();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 4));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCreateReloadPacks", "(Lnet/minecraft/server/packs/resources/ReloadableResourceManager;Ljava/util/List;)Ljava/util/List;", false));
            head.add(new VarInsnNode(ASTORE, 4));
            AsmUtils.injectHead(createReload, head);
            mod = true;
         }
         MethodNode listRes = AsmUtils.findMethod(cn, "listResources", "(Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Map;");
         if (listRes != null) {
            AsmUtils.injectBeforeReturns(listRes, () -> {
               InsnList il = new InsnList();
               int tmp = listRes.maxLocals + 10;
               il.add(new VarInsnNode(ASTORE, tmp));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new VarInsnNode(ALOAD, 2));
               il.add(new VarInsnNode(ALOAD, tmp));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onListResources", "(Ljava/lang/String;Ljava/util/function/Predicate;Ljava/util/Map;)Ljava/util/Map;", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });
   }
}
