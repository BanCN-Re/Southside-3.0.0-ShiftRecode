package dev.southside.mixin.hud;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessage.Line;
import net.minecraft.client.GuiMessageTag.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatHudAccessor {
   @Accessor("trimmedMessages")
   List<Line> getVisibleMessages();

   @Accessor("chatScrollbarPos")
   void setScrolledLines(int n);

   @Accessor("chatScrollbarPos")
   int getScrolledLines();

   @Invoker("getTagIconLeft")
   int invokeGetIndicatorX(Line visible);

   @Invoker("screenToChatX")
   double invokeToChatLineX(double d);

   @Invoker("getHeight")
   int invokeGetHeight();

   @Accessor("minecraft")
   Minecraft getClient();

   @Invoker("screenToChatY")
   double invokeToChatLineY(double d);

   @Invoker("getScale")
   double invokeGetChatScale();

   @Invoker("isChatFocused")
   boolean invokeIsChatFocused();

   @Invoker("addMessage")
   void invokeAddMessage(Component text);

   @Invoker("drawTagIcon")
   void invokeDrawIndicatorIcon(GuiGraphics context, int n, int n2, Icon icon);

   @Invoker("getTimeFactor")
   static double invokeGetMessageOpacityMultiplier(int n) {
      return 0.0;
   }

   @Accessor("newMessageSinceScroll")
   void setHasUnreadNewMessages(boolean flag);

   @Invoker("getLineHeight")
   int invokeGetLineHeight();

   @Invoker("isChatHidden")
   boolean invokeIsChatHidden();

   @Invoker("getMessageEndIndexAt")
   int invokeGetMessageIndex(double x, double y);

   @Invoker("getWidth")
   int invokeGetWidth();

   @Invoker("handleChatQueueClicked")
   boolean invokeMouseClicked(double x, double y);

   @Accessor("newMessageSinceScroll")
   boolean getHasUnreadNewMessages();

   @Invoker("getLinesPerPage")
   int invokeGetVisibleLineCount();

   @Accessor("allMessages")
   List<GuiMessage> getMessages();
}
