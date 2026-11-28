package dev.southside.utils;

import dev.southside.gui.CustomScreen;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class GuiPlatformImpl implements IGuiPlatform {
   private static final long DEFAULT_LONG = 114514L;

   @Override
   public Object getScreen() {
      return CustomScreen.getScreen();
   }

   @Override
   public void performAction(Object obj) {
      CustomScreen.openScreen((Screen)obj);
   }

   @Override
   public boolean isChatScreen() {
      return this.getScreen() instanceof ChatScreen;
   }

   @Override
   public boolean shouldShowDebugHud() {
      return MinecraftAccess.getMc().getDebugOverlay().showDebugScreen();
   }

   @Override
   public void performAction() {
      GuiPlatformImpl.Inner inner = new GuiPlatformImpl.Inner(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, RandomSource.create(DEFAULT_LONG));
      MinecraftAccess.getMc().getSoundManager().play(inner);
   }

   private static class Inner extends AbstractSoundInstance {
      public Inner(SoundEvent soundEvent, SoundSource soundCategory, RandomSource random) {
         super(soundEvent, soundCategory, random);
      }
   }
}
