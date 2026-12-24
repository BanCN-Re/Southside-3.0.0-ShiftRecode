package dev.southside.utils;

import dev.southside.render.GuiLayers;

import dev.southside.utils.math.Clamp;
import dev.southside.patch.McAccess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.Mth;

public class ChatAnimationRenderer {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final Map<Integer, ChatLineAnimation> chatLineAnimationMap = new HashMap<>();
   private static final Set<Integer> integersSet = new HashSet<>();
   private static final Map<Integer, Integer> integerMap = new HashMap<>();
   private static final List<Line> visibles = new ArrayList<>();
   private static int count = -1;
   private static ChatLineAnimation chatLineAnimation;
   private static ChatLineAnimation chatLineAnimationValue;
   private static boolean active;
   private static CubicBezierAnimation cubicBezierAnimation;
   private static int countValue;
   private static float factor;
   private static CubicBezierAnimation cubicBezierAnimationValue;
   private static int countData = Integer.MIN_VALUE;
   private static float factorValue;

   private static List<Line> getVisibleMessages(ChatComponent chat) {
      return McAccess.getObject(ChatComponent.class, chat, "trimmedMessages");
   }

   private static int getScrolledLines(ChatComponent chat) {
      return McAccess.getInt(ChatComponent.class, chat, "chatScrollbarPos");
   }

   private static Minecraft getClient(ChatComponent chat) {
      return McAccess.getObject(ChatComponent.class, chat, "minecraft");
   }

   private static double getChatScale(ChatComponent chat) {
      return Minecraft.getInstance().options.chatScale().get();
   }

   private static boolean isChatFocused(ChatComponent chat) {
      return chat.isChatFocused();
   }

   private static boolean isChatHidden(ChatComponent chat) {
      return Minecraft.getInstance().options.chatVisibility().get() == net.minecraft.world.entity.player.ChatVisiblity.HIDDEN;
   }

   private static int getLineHeight(ChatComponent chat) {
      return McAccess.invoke0(ChatComponent.class, chat, "getLineHeight");
   }

   private static int getWidth(ChatComponent chat) {
      return McAccess.invoke0(ChatComponent.class, chat, "getWidth");
   }

   private static int getVisibleLineCount(ChatComponent chat) {
      return chat.getLinesPerPage();
   }

   public static void render(GuiGraphicsExtractor context, int n, int n2, int n3) {
      ChatComponent chatHud = mc.gui.hud.getChat();
      if (!isChatHidden(chatHud)) {
         int n4 = getVisibleLineCount(chatHud);
         int size = getVisibleMessages(chatHud).size();
         int scrolledLines = getScrolledLines(chatHud);
         boolean flag = isChatFocused(chatHud);
         boolean flag2 = flag || n4 > 0;
         if (active != flag2) {
            if (chatLineAnimationValue == null) {
               chatLineAnimationValue = new ChatLineAnimation(200, 0.0F, 0.0F, active ? 1.0F : 0.0F, 0.0F, 0.0F);
            }

            chatLineAnimationValue.performActionEx(200, 0.0F, 0.0F, flag2 ? 1.0F : 0.0F);
            active = flag2;
         }

         if (countValue != scrolledLines) {
            countValue = scrolledLines;
            float f = cubicBezierAnimation != null && !cubicBezierAnimation.isValid() ? cubicBezierAnimation.getProgress() : factor;
            cubicBezierAnimation = new CubicBezierAnimation(new float[]{0.25F, 0.01F, 0.25F, 1.0F}, 300.0F, f, scrolledLines, false);
         }

         float f2 = scrolledLines;
         if (cubicBezierAnimation != null && !cubicBezierAnimation.isValid()) {
            f2 = cubicBezierAnimation.getProgress();
         }

         factor = f2;
         if (size <= 0) {
            render(context, chatHud, chatLineAnimationValue == null ? 1.0F : chatLineAnimationValue.getProgressImpl());
         } else {
            performAction(chatHud, scrolledLines, n4);
            performAction(chatHud, n);
            onKeyTyped(n);
            performActionEx(chatHud, scrolledLines);
            render(context, chatHud, n, n2, n3, flag, flag2, f2, n4, chatLineAnimationValue == null ? 1.0F : chatLineAnimationValue.getProgressImpl());
         }
      }
   }

   private static void performAction(ChatComponent chat, int n, int n2) {
      visibles.clear();
      int n3 = n + n2;
      List<Line> msgs = getVisibleMessages(chat);

      for (int i = n; i < Math.min(n3, msgs.size()); i++) {
         if (i >= 0) {
            Line visible = msgs.get(i);
            if (visible != null) {
               visibles.add(visible);
            }
         }
      }
   }

   private static void onKeyTyped(int n) {
      for (Line visible : visibles) {
         int n2 = Objects.hash(visible.addedTime(), visible.content());
         if (!integersSet.contains(n2)) {
            getChatLineAnimation(n2, n);
         }
      }
   }

   private static void performAction(ChatComponent chat, int n) {
      if (count != n) {
         count = n;
         List<Line> visibleMessages = getVisibleMessages(chat);
         if (visibleMessages.isEmpty()) {
            chatLineAnimationMap.clear();
            integersSet.clear();
            integerMap.clear();
         } else {
            HashSet<Integer> set = new HashSet<>(visibleMessages.size());

            for (Line visible : visibleMessages) {
               if (visible != null) {
                  set.add(Objects.hash(visible.addedTime(), visible.content()));
               }
            }

            chatLineAnimationMap.keySet().removeIf(integer -> !set.contains(integer));
            integersSet.removeIf(integer2 -> !set.contains(integer2));
            integerMap.keySet().removeIf(integer3 -> !set.contains(integer3));
         }
      }
   }

   private static ChatLineAnimation getChatLineAnimation(int n, int n2) {
      ChatLineAnimation chatLineAnimation2 = chatLineAnimationMap.get(n);
      if (chatLineAnimation2 != null) {
         return chatLineAnimation2;
      }

      integersSet.add(n);
      integerMap.put(n, n2);
      chatLineAnimation2 = new ChatLineAnimation(800, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      chatLineAnimation2.performActionEx(800, 0.0F, 0.0F, 1.0F);
      chatLineAnimationMap.put(n, chatLineAnimation2);
      return chatLineAnimation2;
   }

   private static void render(
      GuiGraphicsExtractor context, ChatComponent chat, int n, int n2, int n3, boolean flag, boolean flag2, float f, int n4, float f2
   ) {
      NanoVGHelper nvg = NanoVGHelper.INSTANCE;
      float f3 = (float)getChatScale(chat);
      int scaledWindowHeight = context.guiHeight();
      context.pose().pushMatrix();
      context.pose().scale(f3, f3);
      context.pose().translate(4.0F, 0.0F);
      int n5 = Mth.floor((scaledWindowHeight - 40) / f3);
      int n6 = getMessageIndex(chat, toChatLineX(chat, n2), toChatLineY(chat, n3));
      Minecraft client = getClient(chat);
      double d = (Double)client.options.chatOpacity().get() * 0.9 + 0.1;
      double d2 = (Double)client.options.textBackgroundOpacity().get();
      double d3 = (Double)client.options.chatLineSpacing().get();
      int n7 = getLineHeight(chat);
      int n8 = (int)Math.round(-8.0 * (d3 + 1.0) + 4.0 * d3);
      ChatAnimationRenderer.Entry entry = getEntry(chat, n, flag, flag2);
      if (chatLineAnimation == null) {
         chatLineAnimation = new ChatLineAnimation(200, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F);
      }

      if (f2 > 0.0F) {
         chatLineAnimation.performAction(200, entry.getWidth(), entry.getHeight(), 1.0F);
      } else {
         chatLineAnimation.performAction(200, 0.0F, 0.0F, 0.0F);
      }

      float progressEx = chatLineAnimation.getProgressEx();
      float progressByIndex = chatLineAnimation.getProgressByIndex();
      float f4 = chatLineAnimation.getProgressWithOffset() * f2;
      if ((entry.getHeight() > 0 || progressByIndex > 0.1F) && f4 > 0.0F) {
         int n9 = (int)(255.0 * d2 * f4);
         // Stays beneath the chat text even while the chat screen is being collected
         GuiLayers.underlay(() -> nvg.performAction(true, l -> performAction(nvg, n5, progressByIndex, progressEx, n9, l)));
      }

      float f5 = -4.0F;
      float f6 = n5 - progressByIndex + 3.0F;
      float f7 = progressEx + 6.0F;
      float f8 = n5 - 1.0F;
      int n10 = Mth.floor((f5 + 4.0F - 2.0F) * f3);
      int n11 = Mth.floor((f6 - 4.0F) * f3);
      int n12 = Mth.ceil((f7 + 4.0F + 2.0F) * f3);
      int n13 = Mth.ceil((f8 + 3.0F) * f3);
      context.enableScissor(n10, n11, n12, n13);
      render(context, chat, n, flag, flag2, d, n7, n8, n5, n6, f, n4, f2, factorValue);
      context.disableScissor();
      context.pose().popMatrix();
   }

   private static void render(
      GuiGraphicsExtractor context,
      ChatComponent chat,
      int n,
      boolean flag,
      boolean flag2,
      double d,
      int n2,
      int n3,
      int n4,
      int n5,
      float f,
      int n6,
      float f2,
      float f3
   ) {
      List<Line> msgs = getVisibleMessages(chat);
      Minecraft client = getClient(chat);
      int n7 = Math.max(0, (int)Math.floor(f) - 1);
      int n8 = Math.min(msgs.size(), (int)Math.ceil(f) + n6 + 1);

      for (int i = n7; i < n8; i++) {
         Line visible = msgs.get(i);
         if (visible != null) {
            int n9 = n - visible.addedTime();
            int n10 = Objects.hash(visible.addedTime(), visible.content());
            if (n9 < 200 || flag || !flag2) {
               double d2 = flag ? 1.0 : getMessageOpacityMultiplier(n9);
               int n11 = (int)(255.0 * d2 * d);
               if (n11 > 3) {
                  ChatLineAnimation chatLineAnimation2 = getChatLineAnimation(n10, n);
                  if (chatLineAnimation2.getProgressAlt() < 0.999F) {
                     chatLineAnimation2.performActionEx(800, 0.0F, 0.0F, 1.0F);
                  }

                  float progressImpl = chatLineAnimation2.getProgressImpl();
                  float clamped = Clamp.clamp((n9 + 1.0F) / 5.0F, 0.0F, 1.0F);
                  float f4 = progressImpl * f2 * clamped;
                  int n12 = (int)(n11 * f4);
                  if (n12 > 3) {
                     float f5 = i - f;
                     int n13 = n4 - (int)(f5 * n2);
                     int n14 = n13 + (int)f3;
                     int n15 = n14 + n3;
                     GuiMessageTag messageIndicator = visible.tag();
                     if (messageIndicator != null) {
                        int n16 = messageIndicator.indicatorColor() & 16777215 | n12 << 24;
                        context.fill(-4, n14 - n2, -2, n14, n16);
                        if (i == n5 && messageIndicator.icon() != null) {
                           int n17 = visible.getTagIconLeft(client.font);
                           GuiMessageTag.Icon icon = messageIndicator.icon();
                           context.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, icon.sprite, n17, n15 + 9 - icon.height - 1, icon.width, icon.height);
                        }
                     }

                     context.text(client.font, visible.content(), (int)chatLineAnimation2.getProgressDirect(), n15, 16777215 + (n12 << 24));
                  }
               }
            }
         }
      }
   }

   private static double toChatLineX(ChatComponent chat, double d) {
      return d / getChatScale(chat) - 4.0;
   }

   private static double toChatLineY(ChatComponent chat, double d) {
      double h = (double)getClient(chat).getWindow().getGuiScaledHeight() - d - 40.0;
      return h / (getChatScale(chat) * getLineHeight(chat));
   }

   private static double getMessageOpacityMultiplier(int n) {
      double d = (double)n / 200.0;
      d = 1.0 - d;
      d *= 10.0;
      d = Clamp.clamp(d, 0.0, 1.0);
      return d * d;
   }

   private static int getMessageIndex(ChatComponent chat, double x, double y) {
      if (isChatFocused(chat)
         && !isChatHidden(chat)
         && x >= -4.0
         && x <= (double)Mth.floor((double)getWidth(chat) / getChatScale(chat))) {
         int idx = Mth.floor(y + (double)getScrolledLines(chat));
         if (idx >= 0 && idx < getVisibleMessages(chat).size()) {
            return idx;
         }
      }
      return -1;
   }

   private static ChatAnimationRenderer.Entry getEntry(ChatComponent chat, int n, boolean flag, boolean flag2) {
      int n2 = 0;
      int n3 = 0;
      Minecraft client = getClient(chat);

      for (Line visible : visibles) {
         int n4 = n - visible.addedTime();
         if (n4 < 200 || flag || !flag2) {
            n2 += getLineHeight(chat);
            int width = client.font.width(visible.content());
            if (width > n3) {
               n3 = width;
            }
         }
      }

      return new ChatAnimationRenderer.Entry(n2, n3);
   }

   private static void performAction(NanoVGHelper nvg, int n, float f, float f2, int n2, long l) {
      nvg.drawRoundedRect(l, -4.0F, n - f, f2 + 10.0F, f + 2.0F, n2 << 24, 3.0F);
   }

   private static void render(GuiGraphicsExtractor context, ChatComponent chat, float f) {
      if (chatLineAnimation != null) {
         chatLineAnimation.performAction(200, 0.0F, 0.0F, 0.0F);
      }

      float f2 = (float)getChatScale(chat);
      int scaledWindowHeight = context.guiHeight();
      int n = Mth.floor((scaledWindowHeight - 40) / f2);
      context.pose().pushMatrix();
      context.pose().scale(f2, f2);
      context.pose().translate(4.0F, 0.0F);
      double d = (Double)getClient(chat).options.textBackgroundOpacity().get();
      if (chatLineAnimation != null) {
         float progressEx = chatLineAnimation.getProgressEx();
         float progressByIndex = chatLineAnimation.getProgressByIndex();
         float f3 = chatLineAnimation.getProgressWithOffset() * f;
         if (f3 > 0.0F) {
            int n2 = (int)(255.0 * d * f3);
            context.fill(-4, n - (int)progressByIndex, (int)progressEx + 8, n, n2 << 24);
         }
      }

      context.pose().popMatrix();
   }

   private static void performActionEx(ChatComponent chat, int n) {
      List<Line> msgs = getVisibleMessages(chat);
      if (msgs.isEmpty()) {
         factorValue = 0.0F;
         countData = Integer.MIN_VALUE;
      } else {
         Line first = msgs.getFirst();
         int n2 = Objects.hash(first.addedTime(), first.content());
         if (countData != Integer.MIN_VALUE && n2 != countData && n == 0) {
            float f = getLineHeight(chat);
            cubicBezierAnimationValue = new CubicBezierAnimation(new float[]{0.22F, 1.0F, 0.36F, 1.0F}, 180.0F, f, 0.0F, false);
         }

         countData = n2;
         factorValue = cubicBezierAnimationValue != null && !cubicBezierAnimationValue.isValid() ? cubicBezierAnimationValue.getProgress() : 0.0F;
      }
   }

   private record Entry(int height, int width) {
      public int getHeight() {
         return this.height;
      }

      public int getWidth() {
         return this.width;
      }
   }
}
