package dev.southside.mixin.hud;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessage.Line;
import net.minecraft.client.Minecraft;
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

   @Invoker("getHeight")
   int invokeGetHeight();

   @Accessor("minecraft")
   Minecraft getClient();

   @Invoker("getScale")
   double invokeGetChatScale();

   @Invoker("isChatFocused")
   boolean invokeIsChatFocused();

   @Invoker("addMessage")
   void invokeAddMessage(Component text);

   @Accessor("newMessageSinceScroll")
   void setHasUnreadNewMessages(boolean flag);

   @Invoker("getLineHeight")
   int invokeGetLineHeight();

   @Invoker("isChatHidden")
   boolean invokeIsChatHidden();

   @Invoker("getWidth")
   int invokeGetWidth();

   @Accessor("newMessageSinceScroll")
   boolean getHasUnreadNewMessages();

   @Invoker("getLinesPerPage")
   int invokeGetVisibleLineCount();

   @Accessor("allMessages")
   List<GuiMessage> getMessages();
}
