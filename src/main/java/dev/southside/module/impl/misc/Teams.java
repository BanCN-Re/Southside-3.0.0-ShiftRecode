package dev.southside.module.impl.misc;

import dev.southside.Southside;
import dev.southside.module.Category;
import dev.southside.module.Module;
import dev.southside.utils.ModeValue;
import java.util.Objects;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;

public class Teams extends Module {
   public static ModeValue mode = new ModeValue("Mode", "Color", "Color", "Scoreboard");

   public Teams() {
      super(Category.Misc, "Teams", "队伍");
   }

   @Nullable
   public static String formatText(Entity entity) {
      if (entity instanceof Player && Module.mc.getConnection() != null) {
         PlayerInfo playerListEntry = Module.mc.getConnection().getPlayerInfo(entity.getUUID());
         if (playerListEntry == null) {
            return null;
         }

         PlayerTeam scoreboardTeam = playerListEntry.getTeam();
         return scoreboardTeam != null ? scoreboardTeam.getName() : null;
      } else {
         return null;
      }
   }

   public static boolean isValidTarget(Entity entity) {
      if (entity instanceof Player && Module.mc.player != null) {
         if (!Southside.INSTANCE.getModuleManager().getModule(Teams.class).isEnabled()) {
            return false;
         } else {
            return getMode() == Teams.Mode.COLOR
               ? entity.getTeamColor() == Module.mc.player.getTeamColor()
               : Objects.equals(formatText(entity), formatText(Module.mc.player));
         }
      } else {
         return false;
      }
   }

   public static Teams.Mode getMode() {
      return mode.getDisplayTextEx().equals("Color") ? Teams.Mode.COLOR : Teams.Mode.SCOREBOARD;
   }

   public enum Mode {
      SCOREBOARD,
      COLOR;


      // $VF: synthetic method
      private static Teams.Mode[] createValues() {
         return new Teams.Mode[]{SCOREBOARD, COLOR};
      }


   }
}
