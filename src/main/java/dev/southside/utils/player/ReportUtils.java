package dev.southside.utils.player;

import dev.southside.Southside;
import dev.southside.event.EventTarget;
import dev.southside.event.events.ScreenEvent;
import dev.southside.utils.IText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

public class ReportUtils {
   private static final Minecraft mc = Minecraft.getInstance();
   private static boolean active;

   public static void applyText(String text) {
      if (mc.player != null && mc.player.connection != null) {
         active = true;
         Southside.INSTANCE.getEventBus().subscribeClass(ReportUtils.class);
         mc.player.connection.sendUnsignedCommand("report " + text);
         applyText("Sending report for " + text + "...", null);
      } else {
         applyText("Player is not in game.", ChatFormatting.RED);
      }
   }

   @EventTarget
   public static void onScreen(ScreenEvent screenEvent) {
      if (active && screenEvent.screen instanceof ContainerScreen genericContainerScreen) {
         active = false;
         new Thread(() -> performAction(genericContainerScreen)).start();
      }
   }

   private static void performAction(ContainerScreen genericContainerScreen) {
      long now = System.currentTimeMillis();

      while (System.currentTimeMillis() - now < 2000L) {
         for (Slot slot : ((ChestMenu)genericContainerScreen.getMenu()).slots) {
            if (slot.getItem().getItem() == Items.DIAMOND_SWORD) {
               mc.execute(() -> performAction(genericContainerScreen, slot));
               return;
            }
         }

         try {
            Thread.sleep(50L);
         } catch (InterruptedException e) {
         }
      }

      mc.execute(ReportUtils::performAction);
   }

   private static void performAction(ContainerScreen genericContainerScreen, Slot slot) {
      short s = 30132;
      mc.gameMode.handleInventoryMouseClick(((ChestMenu)genericContainerScreen.getMenu()).containerId, slot.index, 0, ClickType.PICKUP, mc.player);
      short s2 = -17274;
      applyText("Report submitted.", null);
      Southside.INSTANCE.getEventBus().unsubscribeClass(ReportUtils.class);
   }

   private static void performAction() {
      applyText("Diamond sword not found in report menu (timeout 2s).", ChatFormatting.RED);
      Southside.INSTANCE.getEventBus().unsubscribeClass(ReportUtils.class);
   }

   private static void applyText(String text, ChatFormatting formatting) {
      if (mc.gui != null) {
         MutableComponent text2 = Component.literal(text);
         if (formatting != null) {
            text2.setStyle(Style.EMPTY.withColor(formatting));
         }

         mc.gui.getChat().addMessage(Component.empty().append(IText.TEXT).append(text2));
      }
   }
}
