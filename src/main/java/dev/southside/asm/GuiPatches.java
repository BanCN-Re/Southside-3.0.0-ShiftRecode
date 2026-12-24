package dev.southside.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class GuiPatches implements Opcodes {
   private static final String HOOKS = "dev/southside/patch/hooks/GuiHooks";
   private static final String CTX_ONLY = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";

   private GuiPatches() {
   }

   public static void register(PatchEngine engine) {
      engine.register("net/minecraft/client/gui/Hud", cn -> {
         boolean mod = false;
         MethodNode eff = AsmUtils.findMethod(cn, "extractEffects", CTX_ONLY);
         if (eff != null) {
            cancelIf(eff, new InsnList(), "shouldCancelEffects", "()Z");
            mod = true;
         }
         MethodNode hb = AsmUtils.findMethod(cn, "extractItemHotbar", CTX_ONLY);
         if (hb != null) {
            InsnList args = new InsnList();
            args.add(new VarInsnNode(ALOAD, 0));
            args.add(new VarInsnNode(ALOAD, 1));
            cancelIf(hb, args, "onRenderHotbarHead", "(Lnet/minecraft/client/gui/Hud;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)Z");
            mod = true;
         }
         for (String name : new String[]{"extractPlayerHealth", "extractVehicleHealth"}) {
            MethodNode m = AsmUtils.findMethod(cn, name, CTX_ONLY);
            if (m != null) {
               AsmUtils.injectBeforeReturns(m, () -> withContext(1, "restoreStatusBars"));
               AsmUtils.injectHead(m, withContext(1, "raiseStatusBars"));
               mod = true;
            }
         }
         MethodNode sb = AsmUtils.findMethod(cn, "displayScoreboardSidebar", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V");
         if (sb != null) {
            cancelIf(sb, new InsnList(), "shouldCancelScoreboardSidebar", "()Z");
            mod = true;
         }
         MethodNode deco = AsmUtils.findMethod(cn, "extractHotbarAndDecorations", CTX_ONLY);
         if (deco != null) {
            String bar = "net/minecraft/client/gui/contextualbar/ContextualBar";
            String barHook = "(Lnet/minecraft/client/gui/contextualbar/ContextualBar;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";
            AsmUtils.redirectInvoke(deco, bar, "extractBackground", CTX_ONLY, -1, HOOKS, "contextualBarBackground", barHook);
            AsmUtils.redirectInvoke(deco, bar, "extractRenderState", CTX_ONLY, -1, HOOKS, "contextualBarState", barHook);
            String level = "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V";
            AsmUtils.redirectInvoke(deco, bar, "extractExperienceLevel", level, -1, HOOKS, "experienceLevel", level);
            mod = true;
         }
         return mod;
      });

      engine.register("net/minecraft/client/gui/Gui", cn -> {
         MethodNode ex = AsmUtils.findMethod(cn, "extractRenderState", "(Lnet/minecraft/client/DeltaTracker;ZZ)V");
         if (ex == null) return false;
         int local = extractorLocal(ex);
         if (local < 0) {
            AsmUtils.MISSES.add("in extractRenderState: GuiGraphicsExtractor local");
            return false;
         }
         java.util.function.Supplier<InsnList> beforeScreen = () -> {
            InsnList il = new InsnList();
            il.add(new InsnNode(DUP));
            il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "beforeScreenExtraction", CTX_ONLY, false));
            return il;
         };
         AsmUtils.injectBeforeInvoke(ex, "net/minecraft/client/gui/screens/Overlay", "extractRenderState", CTX_ONLY, -1, beforeScreen);
         AsmUtils.injectBeforeInvoke(ex, "net/minecraft/client/gui/screens/Screen", "extractRenderStateWithTooltipAndSubtitles", CTX_ONLY, -1, beforeScreen);
         AsmUtils.injectBeforeReturns(ex, () -> withContext(local, "afterGuiExtraction"));
         InsnList head = new InsnList();
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "onGuiExtractionHead", "()V", false));
         AsmUtils.injectHead(ex, head);
         return true;
      });

      engine.register("net/minecraft/client/gui/components/ChatComponent", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "extractRenderState",
            "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V");
         if (r == null) return false;
         InsnList args = new InsnList();
         args.add(new VarInsnNode(ALOAD, 1));
         args.add(new VarInsnNode(ILOAD, 3));
         cancelIf(r, args, "onChatRenderHead", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)Z");
         return true;
      });

      engine.register("net/minecraft/client/gui/components/PlayerTabOverlay", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "extractContents", "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V");
         if (r == null) return false;
         return AsmUtils.redirectInvoke(r, "net/minecraft/client/gui/components/PlayerTabOverlay", "getNameForDisplay",
            "(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;", -1,
            HOOKS, "redirectPlayerTabName",
            "(Lnet/minecraft/client/gui/components/PlayerTabOverlay;Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;") > 0;
      });

      engine.register("net/minecraft/client/gui/screens/Screen", cn -> {
         boolean mod = false;
         MethodNode rwts = AsmUtils.findMethod(cn, "extractRenderStateWithTooltipAndSubtitles", CTX_ONLY);
         if (rwts != null) {
            AsmUtils.injectBeforeReturns(rwts, () -> withContext(1, "onScreenRenderTail"));
            mod = true;
         }
         MethodNode click = AsmUtils.findMethod(cn, "defaultHandleGameClickEvent", "(Lnet/minecraft/network/chat/ClickEvent;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;)V");
         if (click != null) {
            InsnList args = new InsnList();
            args.add(new VarInsnNode(ALOAD, 0));
            cancelIf(click, args, "onHandleTextClickHead", "(Lnet/minecraft/network/chat/ClickEvent;)Z");
            mod = true;
         }
         return mod;
      });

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

      engine.register("net/minecraft/client/gui/screens/inventory/AbstractContainerScreen", cn -> {
         MethodNode r = AsmUtils.findMethod(cn, "extractRenderState", CTX_ONLY);
         if (r == null) return false;
         InsnList args = new InsnList();
         args.add(new VarInsnNode(ALOAD, 0));
         args.add(new VarInsnNode(ALOAD, 1));
         cancelIf(r, args, "onContainerRenderHead", "(Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;Lnet/minecraft/client/gui/GuiGraphicsExtractor;)Z");
         return true;
      });

      engine.register("net/minecraft/client/gui/screens/inventory/ContainerScreen", cn -> {
         MethodNode bg = AsmUtils.findMethod(cn, "extractBackground", CTX_ONLY);
         if (bg == null) return false;
         cancelIf(bg, new InsnList(), "isSilentStealing", "()Z");
         return true;
      });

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

      engine.register("net/minecraft/client/multiplayer/chat/GuiMessage$Line", cn -> {
         MethodNode init = AsmUtils.findMethod(cn, "<init>", "(Lnet/minecraft/client/multiplayer/chat/GuiMessage;Lnet/minecraft/util/FormattedCharSequence;Z)V");
         if (init == null) return false;
         InsnList head = new InsnList();
         head.add(new VarInsnNode(ALOAD, 2));
         head.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "wrapChatLineContent", "(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/util/FormattedCharSequence;", false));
         head.add(new VarInsnNode(ASTORE, 2));
         AsmUtils.injectHead(init, head);
         return true;
      });

      engine.register("net/minecraft/client/gui/components/EditBox", cn -> {
         boolean mod = false;
         MethodNode foc = AsmUtils.findMethod(cn, "setFocused", "(Z)V");
         if (foc != null) {
            AsmUtils.injectBeforeReturns(foc, () -> widgetFlag("onEditBoxFocus", "Lnet/minecraft/client/gui/components/EditBox;"));
            mod = true;
         }
         MethodNode ed = AsmUtils.findMethod(cn, "setEditable", "(Z)V");
         if (ed != null) {
            AsmUtils.injectBeforeReturns(ed, () -> widgetFlag("onEditBoxEditable", "Lnet/minecraft/client/gui/components/EditBox;"));
            mod = true;
         }
         MethodNode rw = AsmUtils.findMethod(cn, "extractWidgetRenderState", CTX_ONLY);
         if (rw != null) {
            AsmUtils.injectBeforeReturns(rw, () -> widgetRender("onEditBoxRenderTail", "Lnet/minecraft/client/gui/components/EditBox;"));
            mod = true;
         }
         return mod;
      });

      engine.register("net/minecraft/client/gui/components/MultiLineEditBox", cn -> {
         boolean mod = false;
         MethodNode foc = AsmUtils.findMethod(cn, "setFocused", "(Z)V");
         if (foc != null) {
            AsmUtils.injectBeforeReturns(foc, () -> widgetFlag("onMultiLineEditBoxFocus", "Lnet/minecraft/client/gui/components/MultiLineEditBox;"));
            mod = true;
         }
         MethodNode rc = AsmUtils.findMethod(cn, "extractContents", CTX_ONLY);
         if (rc != null) {
            AsmUtils.injectBeforeReturns(rc, () -> widgetRender("onMultiLineEditBoxRenderTail", "Lnet/minecraft/client/gui/components/MultiLineEditBox;"));
            mod = true;
         }
         return mod;
      });
   }

   private static void cancelIf(MethodNode method, InsnList args, String hook, String desc) {
      LabelNode cont = new LabelNode();
      args.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hook, desc, false));
      args.add(new JumpInsnNode(IFEQ, cont));
      args.add(new InsnNode(RETURN));
      args.add(cont);
      AsmUtils.injectHead(method, args);
   }

   private static InsnList withContext(int local, String hook) {
      InsnList il = new InsnList();
      il.add(new VarInsnNode(ALOAD, local));
      il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hook, CTX_ONLY, false));
      return il;
   }

   private static InsnList widgetFlag(String hook, String widget) {
      InsnList il = new InsnList();
      il.add(new VarInsnNode(ALOAD, 0));
      il.add(new VarInsnNode(ILOAD, 1));
      il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hook, "(" + widget + "Z)V", false));
      return il;
   }

   private static InsnList widgetRender(String hook, String widget) {
      InsnList il = new InsnList();
      il.add(new VarInsnNode(ALOAD, 0));
      il.add(new VarInsnNode(ALOAD, 1));
      il.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hook, "(" + widget + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", false));
      return il;
   }

   private static int extractorLocal(MethodNode method) {
      for (AbstractInsnNode insn : method.instructions) {
         if (insn instanceof MethodInsnNode call && call.name.equals("<init>")
            && call.owner.equals("net/minecraft/client/gui/GuiGraphicsExtractor")
            && call.getNext() instanceof VarInsnNode store && store.getOpcode() == ASTORE) {
            return store.var;
         }
      }
      return -1;
   }
}
