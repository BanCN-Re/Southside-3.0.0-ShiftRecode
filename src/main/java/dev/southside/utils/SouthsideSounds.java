package dev.southside.utils;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class SouthsideSounds {
   public static final Identifier SIGMA_ACTIVATE_ID;
   public static final Identifier SIGMA_DEACTIVATE_ID;
   public static final Identifier TOGGLE_ON_ID;
   public static final Identifier TOGGLE_OFF_ID;
   public static final Identifier PIANO_ON_ID;
   public static final Identifier PIANO_OFF_ID;
   public static final SoundEvent SIGMA_ACTIVATE;
   public static final SoundEvent SIGMA_DEACTIVATE;
   public static final SoundEvent TOGGLE_ON;
   public static final SoundEvent TOGGLE_OFF;
   public static final SoundEvent PIANO_ON;
   public static final SoundEvent PIANO_OFF;

   private SouthsideSounds() {
   }

   public static void register() {
      for (SoundEvent sound : new SoundEvent[] {SIGMA_ACTIVATE, SIGMA_DEACTIVATE, TOGGLE_ON, TOGGLE_OFF, PIANO_ON, PIANO_OFF}) {
         Registry.register(BuiltInRegistries.SOUND_EVENT, sound.location(), sound);
      }
   }

   static {
      SIGMA_ACTIVATE_ID = Identifier.parse("southside:sactivate");
      SIGMA_DEACTIVATE_ID = Identifier.parse("southside:sdeactivate");
      TOGGLE_ON_ID = Identifier.fromNamespaceAndPath("southside", "toggleon");
      TOGGLE_OFF_ID = Identifier.fromNamespaceAndPath("southside", "toggleoff");
      PIANO_ON_ID = Identifier.fromNamespaceAndPath("southside", "toggleon2");
      PIANO_OFF_ID = Identifier.fromNamespaceAndPath("southside", "toggleoff2");
      SIGMA_ACTIVATE = SoundEvent.createVariableRangeEvent(SIGMA_ACTIVATE_ID);
      SIGMA_DEACTIVATE = SoundEvent.createVariableRangeEvent(SIGMA_DEACTIVATE_ID);
      TOGGLE_ON = SoundEvent.createVariableRangeEvent(TOGGLE_ON_ID);
      TOGGLE_OFF = SoundEvent.createVariableRangeEvent(TOGGLE_OFF_ID);
      PIANO_ON = SoundEvent.createVariableRangeEvent(PIANO_ON_ID);
      PIANO_OFF = SoundEvent.createVariableRangeEvent(PIANO_OFF_ID);
   }
}
