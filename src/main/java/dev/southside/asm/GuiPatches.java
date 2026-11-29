package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class GuiPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/GuiHooks";

   private GuiPatches() {
   }

   public static void register(PatchEngine engine) {
      // 1. Gui
      engine.register("net/minecraft/client/gui/Gui", cn -> {
         boolean mod = false;
         MethodNode eff = AsmUtils.findMethod(cn, "renderEffects", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V");
         if (eff != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelEffects", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(eff, head);
            mod = true;
         }
         MethodNode hb = AsmUtils.findMethod(cn, "renderItemHotbar", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V");
         if (hb != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new VarInsnNode(ALOAD, 2));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRenderHotbarHead", "(Lnet/minecraft/client/gui/Gui;Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(hb, head);
            mod = true;
         }
         MethodNode hp = AsmUtils.findMethod(cn, "renderPlayerHealth", "(Lnet/minecraft/client/gui/GuiGraphics;)V");
         if (hp != null) {
            AsmUtils.delegateWholeMethod(hp, HOOKS, "renderPlayerHealth", "(Lnet/minecraft/client/gui/Gui;Lnet/minecraft/client/gui/GuiGraphics;)V");
            mod = true;
         }
         MethodNode sb = AsmUtils.findMethod(cn, "displayScoreboardSidebar", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V");
         if (sb != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelScoreboardSidebar", "()Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(sb, head);
            mod = true;
         }
         MethodNode ctxBg = AsmUtils.findMethod(cn, "renderContextualInfoBarBackground", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V");
         if (ctxBg != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new VarInsnNode(ALOAD, 1));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onRenderContextualInfoBarBg", "(Lnet/minecraft/client/gui/Gui;Lnet/minecraft/client/gui/GuiGraphics;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(ctxBg, head);
            mod = true;
         }
         MethodNode ctxBar = AsmUtils.findMethod(cn, "renderContextualInfoBar", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V");
         if (ctxBar != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelContextualBar", "(Lnet/minecraft/client/gui/Gui;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(ctxBar, head);
            mod = true;
         }
         MethodNode expLvl = AsmUtils.findMethod(cn, "renderExperienceLevel", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V");
         if (expLvl != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "shouldCancelExperienceLevel", "(Lnet/minecraft/client/gui/Gui;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(expLvl, head);
            mod = true;
         }
         return mod;
      });

      // 2. ChatComponent
      engine.register("net/minecraft/client/gui/components/ChatComponent", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;IIIZZ)V");
         if (r == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new VarInsnNode(ILOAD, 3));
         head.add(new VarInsnNode(ILOAD, 4));
         head.add(new VarInsnNode(ILOAD, 5));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onChatRenderHead", "(Lnet/minecraft/client/gui/GuiGraphics;III)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(r, head);
         return true;
      });

      // 3. PlayerTabOverlay
      engine.register("net/minecraft/client/gui/components/PlayerTabOverlay", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V");
         if (r == null) return false;
         return AsmUtils.redirectInvoke(r, "net/minecraft/client/gui/components/PlayerTabOverlay", "getNameForDisplay",
            "(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;", -1,
            HOOKS, "redirectPlayerTabName",
            "(Lnet/minecraft/client/gui/components/PlayerTabOverlay;Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;") > 0;
      });

      // 4. Screen
      engine.register("net/minecraft/client/gui/screens/Screen", cn -> {
         boolean mod = false;
         MethodNode rwts = AsmUtils.findMethod(cn, "renderWithTooltipAndSubtitles", "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
         if (rwts != null) {
            AsmUtils.injectBeforeReturns(rwts, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onScreenRenderTail", "(Lnet/minecraft/client/gui/GuiGraphics;)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode click = AsmUtils.findMethod(cn, "defaultHandleGameClickEvent", "(Lnet/minecraft/network/chat/ClickEvent;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;)V");
         if (click != null) {
            InsnList head = new InsnList();
            LabelNode cont = new LabelNode();
            head.add(new VarInsnNode(ALOAD, 0));
            head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onHandleTextClickHead", "(Lnet/minecraft/network/chat/ClickEvent;)Z", false));
            head.add(new JumpInsnNode(IFEQ, cont));
            head.add(new InsnNode(RETURN));
            head.add(cont);
            AsmUtils.injectHead(click, head);
            mod = true;
         }
         return mod;
      });

      // 5. ServerReconfigScreen
      engine.register("net/minecraft/client/gui/screens/multiplayer/ServerReconfigScreen", cn -> {
         boolean mod = false;
         for (String name : new String[]{"tick", "init"}) {
            MethodNode m = AsmUtils.findMethod(cn, name, "()V");
            if (m != null) {
               AsmUtils.injectBeforeReturns(m, () -> {
                  InsnList il = new InsnList();
                  il.add(new VarInsnNode(ALOAD, 0));
                  il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "enableReconfigDisconnect", "(Lnet/minecraft/client/gui/screens/multiplayer/ServerReconfigScreen;)V", false));
                  return il;
               });
               mod = true;
            }
         }
         return mod;
      });

      // 6. ContainerScreen
      engine.register("net/minecraft/client/gui/screens/inventory/ContainerScreen", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "render", "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
         if (r == null) return false;
         InsnList head = new InsnList();
         LabelNode cont = new LabelNode();
         head.add(new VarInsnNode(ALOAD, 0));
         head.add(new VarInsnNode(ALOAD, 1));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onContainerRenderHead", "(Lnet/minecraft/client/gui/screens/inventory/ContainerScreen;Lnet/minecraft/client/gui/GuiGraphics;)Z", false));
         head.add(new JumpInsnNode(IFEQ, cont));
         head.add(new InsnNode(RETURN));
         head.add(cont);
         AsmUtils.injectHead(r, head);
         return true;
      });

      // 7. CommandSuggestions
      engine.register("net/minecraft/client/gui/components/CommandSuggestions", cn -> {
         MethodNode m = AsmUtils.findMethod(cn, "updateCommandInfo", "()V");
         if (m == null) return false;
         return AsmUtils.injectBeforeInvoke(m, "com/mojang/brigadier/StringReader", "canRead", "()Z", 0, () -> {
            InsnList il = new InsnList();
            LabelNode cont = new LabelNode();
            il.add(new InsnNode(DUP));
            il.add(new VarInsnNode(ALOAD, 0));
            il.add(new InsnNode(SWAP));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onCommandSuggestionsBeforeCanRead",
               "(Lnet/minecraft/client/gui/components/CommandSuggestions;Lcom/mojang/brigadier/StringReader;)Z", false));
            il.add(new JumpInsnNode(IFEQ, cont));
            il.add(new InsnNode(POP));
            il.add(new InsnNode(RETURN));
            il.add(cont);
            return il;
         }) > 0;
      });

      // 8. GuiMessage$Line
      engine.register("net/minecraft/client/GuiMessage$Line", cn -> {
         MethodNode init = AsmUtils.findMethod(cn, "<init>", "(ILnet/minecraft/util/FormattedCharSequence;Lnet/minecraft/client/GuiMessageTag;Z)V");
         if (init == null) return false;
         InsnList head = new InsnList();
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "wrapChatLineContent", "(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/util/FormattedCharSequence;", false));
         head.add(new VarInsnNode(ASTORE, 2));
         AsmUtils.injectHead(init, head);
         return true;
      });

      // 9. EditBox
      engine.register("net/minecraft/client/gui/components/EditBox", cn -> {
         boolean mod = false;
         MethodNode foc = AsmUtils.findMethod(cn, "setFocused", "(Z)V");
         if (foc != null) {
            AsmUtils.injectBeforeReturns(foc, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ILOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEditBoxFocus", "(Lnet/minecraft/client/gui/components/EditBox;Z)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode ed = AsmUtils.findMethod(cn, "setEditable", "(Z)V");
         if (ed != null) {
            AsmUtils.injectBeforeReturns(ed, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ILOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEditBoxEditable", "(Lnet/minecraft/client/gui/components/EditBox;Z)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode rw = AsmUtils.findMethod(cn, "renderWidget", "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
         if (rw != null) {
            AsmUtils.injectBeforeReturns(rw, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onEditBoxRenderTail", "(Lnet/minecraft/client/gui/components/EditBox;Lnet/minecraft/client/gui/GuiGraphics;)V", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 11. MultiLineEditBox
      engine.register("net/minecraft/client/gui/components/MultiLineEditBox", cn -> {
         boolean mod = false;
         MethodNode foc = AsmUtils.findMethod(cn, "setFocused", "(Z)V");
         if (foc != null) {
            AsmUtils.injectBeforeReturns(foc, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ILOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMultiLineEditBoxFocus", "(Lnet/minecraft/client/gui/components/MultiLineEditBox;Z)V", false));
               return il;
            });
            mod = true;
         }
         MethodNode rc = AsmUtils.findMethod(cn, "renderContents", "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V");
         if (rc != null) {
            AsmUtils.injectBeforeReturns(rc, () -> {
               InsnList il = new InsnList();
               il.add(new VarInsnNode(ALOAD, 0));
               il.add(new VarInsnNode(ALOAD, 1));
               il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onMultiLineEditBoxRenderTail", "(Lnet/minecraft/client/gui/components/MultiLineEditBox;Lnet/minecraft/client/gui/GuiGraphics;)V", false));
               return il;
            });
            mod = true;
         }
         return mod;
      });

      // 12. AbstractSignEditScreen
      engine.register("net/minecraft/client/gui/screens/inventory/AbstractSignEditScreen", cn -> {
         MethodNode rst = AsmUtils.findMethod(cn, "renderSignText", "(Lnet/minecraft/client/gui/GuiGraphics;)V");
         if (rst == null) return false;
         AsmUtils.injectBeforeReturns(rst, () -> {
            InsnList il = new InsnList();
            il.add(new VarInsnNode(ALOAD, 0));
            il.add(new VarInsnNode(ALOAD, 1));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onSignEditRenderTail", "(Lnet/minecraft/client/gui/screens/inventory/AbstractSignEditScreen;Lnet/minecraft/client/gui/GuiGraphics;)V", false));
            return il;
         });
         return true;
      });
   }
}
