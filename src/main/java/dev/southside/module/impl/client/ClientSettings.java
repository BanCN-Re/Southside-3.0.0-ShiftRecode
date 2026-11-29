package dev.southside.module.impl.client;

import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.NumberValue;
import dev.southside.utils.ModeValue;

public class ClientSettings extends Module {
   public static final ModeValue soundStyle;
   public static final NumberValue soundVolume;
   public static final ModeValue progressBarStyle;
   public static final NumberValue progressBarYOffset;

   public ClientSettings() {
      super(Category.Client, "ClientSettings", "Setting for Client");
   }

   @Override
   public void postInit() {
      super.postInit();
      this.hideIf(soundVolume.getLabel(), () -> soundStyle.matches("None"));
   }

   @Override
   public void onEnable() {
      this.setEnabled(false);
   }

   // $VF: Irreducible bytecode was duplicated to produce valid code
   static {
      soundStyle = new ModeValue("Sound Style", "Default", "None", "Default", "Piano", "Sigma");
      soundVolume = new NumberValue("Volume", 1, 0.1, 1, 0.01);
      progressBarStyle = new ModeValue("ProgressBar Style", "Simple", "Simple", "Classic");
      progressBarYOffset = new NumberValue("ProgressBar Y Offset", 20, 0, 200, 1);
   }
}
