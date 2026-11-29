package dev.southside.module.impl.movement;

import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.module.values.BooleanValue;
import dev.southside.utils.ModeValue;
import dev.southside.utils.rotation.MoveFixMode;

public class StrafeFix extends Module {
   public final ModeValue mode = new ModeValue("Mode", "Silent", "Silent", "Strict", "Off");
   public final BooleanValue targetStrafe = new BooleanValue("Target Strafe", false);

   public StrafeFix() {
      super(Category.Movement, "StrafeFix", "MOVEFIX ", true);
   }

   public MoveFixMode getMoveFixMode() {
      String displayTextEx = this.mode.getDisplayTextEx();
      if (displayTextEx.equals("Silent") && (Boolean)this.targetStrafe.getValue() && mc2.options != null && mc2.options.keyJump.isDown()) {
         return MoveFixMode.Strict;
      }

      return switch (displayTextEx) {
         case "Silent" -> MoveFixMode.Silent;
         case "Strict" -> MoveFixMode.Strict;
         default -> MoveFixMode.Off;
      };
   }
}
