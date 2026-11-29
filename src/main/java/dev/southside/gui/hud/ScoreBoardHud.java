package dev.southside.gui.hud;

import cc.polyfrost.oneconfig.hud.Hud;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.southside.Southside;
import dev.southside.patch.McAccess;
import net.minecraft.client.gui.Gui;
import dev.southside.module.ModuleManager;
import dev.southside.module.impl.render.ScoreBoard;
import dev.southside.module.values.BooleanValue;
import dev.southside.render.UIMatrixStack;
import dev.southside.utils.NanoVGHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;

public class ScoreBoardHud extends Hud {
   private static final Component COLON_TEXT = Component.literal(": ");
   private static final float DEFAULT_FLOAT = 5.0F;
   private static final float DEFAULT_FLOAT_VALUE = 16.0F;
   private static final float DEFAULT_FLOAT_DATA = 9.0F;
   @SerializedName("noScore")
   public final BooleanValue noScore = new BooleanValue("No Score", true);
   private static final long DEFAULT_LONG = 15L;

   public ScoreBoardHud(float x, float y, float z) {
      super(x, y, 1, z);
   }

   private boolean isValidImpl() {
      ScoreBoard scoreBoard = this.getScoreBoard();
      return scoreBoard != null && scoreBoard.style.matches("Vanilla");
   }

   private boolean isValidDirect() {
      ScoreBoard scoreBoard = this.getScoreBoard();
      return scoreBoard != null && scoreBoard.style.matches("Simple");
   }

   private boolean isValidSafe() {
      return this.noScore == null || (Boolean)this.noScore.getValue();
   }

   private ScoreBoard getScoreBoard() {
      Southside southside = Southside.INSTANCE;
      return southside != null && southside.getModuleManager() != null
         ? southside.getModuleManager()
            .modules
            .stream()
            .filter(module -> ModuleManager.isValid(ScoreBoard.class, module))
            .map(ScoreBoard.class::cast)
            .findFirst()
            .orElse(null)
         : null;
   }

   @Override
   public float computeFloat(float f, boolean flag) {
      ScoreBoardHud.Entry2 entry2 = this.getEntry2(flag);
      return entry2 == null ? 0.0F : (entry2.getWidth() + (this.isValidImpl() ? 8.0F : 10.0F)) * f;
   }

   @Override
   public float setScale(float f, boolean flag) {
      ScoreBoardHud.Entry2 entry2 = this.getEntry2(flag);
      return entry2 == null ? 0.0F : computeFloat(entry2, this.isValidImpl()) * f;
   }

   private static float computeFloat(ScoreBoardHud.Entry2 entry2, boolean flag) {
      if (flag) {
         return Math.max((entry2.getLines().length + 1) * 9.0F, 13.0F);
      }

      float f = entry2.getLines().length > 0 ? entry2.getLines().length * 9.0F + 10.0F : 19.0F;
      return 16.0F + f;
   }

   @Override
   public void draw(GuiGraphics context, UIMatrixStack matrices, float f, float f2, float f3, boolean flag) {
      ScoreBoardHud.Entry2 entry2 = this.getEntry2(flag);
      if (entry2 != null) {
         boolean isValidImpl = this.isValidImpl();
         float f4 = entry2.getWidth() + (isValidImpl ? 8.0F : 10.0F);
         float f5 = computeFloat(entry2, isValidImpl);
         this.draw(f, f2, f4, f5, f3, isValidImpl);
         this.draw(context, entry2, f, f2, f3, isValidImpl);
      }
   }

   private void draw(float f, float f2, float f3, float f4, float f5, boolean flag) {
      NanoVGHelper nvg = NanoVGHelper.INSTANCE;
      if (flag) {
         nvg.performAction(true, l -> {
            nvg.drawRect(l, f, f2, f3 * f5, f4 * f5, 1342177280);
            nvg.drawRect(l, f, f2, f3 * f5, 9.0F * f5, 1613770800);
         });
      } else if (this.isValidDirect()) {
         nvg.performAction(true, l2 -> {
            nvg.drawRect(l2, f, f2, f3 * f5, f4 * f5, -1275068416);
            nvg.drawRect(l2, f, f2, f3 * f5, 16.0F * f5, 553648127);
         });
      } else {
         int textBackgroundColor = mc.options.getBackgroundColor(0.3F);
         int textBackgroundColor2 = mc.options.getBackgroundColor(0.4F);
         nvg.performAction(true, l3 -> {
            float f6 = 5.0F * f5;
            nvg.drawRoundedRect(l3, f, f2, f3 * f5, f4 * f5, textBackgroundColor, f6);
            nvg.drawRoundedRectVaried(l3, f, f2, f3 * f5, 16.0F * f5, textBackgroundColor2, f6, f6, 0.0F, 0.0F);
         });
      }
   }

   private void draw(GuiGraphics context, ScoreBoardHud.Entry2 entry2, float f, float f2, float f3, boolean flag) {
      Matrix3x2fStack matrices = context.pose();
      matrices.pushMatrix();
      matrices.translate(f, f2);
      matrices.scale(f3, f3);
      int n = flag ? 4 : 5;
      int n2 = flag ? (int)((entry2.getWidth() + 8.0F - entry2.getTitleWidth()) / 2.0F) : (int)(n + (entry2.getWidth() - entry2.getTitleWidth()) / 2.0F);
      context.drawString(mc.font, entry2.getTitle(), n2, flag ? 1 : 5, -1, false);
      float f4 = flag ? 9.0F : 21.0F;
      ScoreBoardHud.Entry[] lines = entry2.getLines();

      for (int i = 0; i < lines.length; i++) {
         ScoreBoardHud.Entry entry = lines[i];
         int n3 = (int)(f4 + i * 9.0F);
         context.drawString(mc.font, entry.getName(), n, n3, -1, false);
         this.render(context, entry2, entry, n, n3);
      }

      matrices.popMatrix();
   }

   private void render(GuiGraphics context, ScoreBoardHud.Entry2 entry2, ScoreBoardHud.Entry entry, int n, int n2) {
      if (!this.isValidSafe() && entry.getScoreWidth() > 0) {
         int n3 = n + entry2.getWidth() - entry.getScoreWidth();
         context.drawString(mc.font, COLON_TEXT, n3 - entry2.getSeparatorWidth(), n2, -1, false);
         context.drawString(mc.font, entry.getScore(), n3, n2, -1, false);
      }
   }

   private ScoreBoardHud.Entry2 getEntry2(boolean flag) {
      Objective scoreboardObjective = this.getScoreboardObjective();
      Gui inGameHud = mc.gui;
      if (inGameHud == null) {
         return null;
      }

      Font textRenderer = inGameHud.getFont();
      if (scoreboardObjective == null) {
         if (!flag) {
            return null;
         }

         ScoreBoardHud.Entry[] entryArray = new ScoreBoardHud.Entry[]{
            getEntry(textRenderer, "Player 1", "12"), getEntry(textRenderer, "Player 2", "7"), getEntry(textRenderer, "Player 3", "3")
         };
         return this.getEntry2(Component.literal("Scoreboard"), entryArray, textRenderer);
      } else {
         return this.getEntry2(scoreboardObjective.getDisplayName(), this.getEntryArray(scoreboardObjective, textRenderer), textRenderer);
      }
   }

   private Objective getScoreboardObjective() {
      if (mc.level == null) {
         return null;
      }

      Scoreboard scoreboard = mc.level.getScoreboard();
      PlayerTeam team = mc.player == null ? null : scoreboard.getPlayersTeam(mc.player.getScoreboardName());
      if (team != null) {
         DisplaySlot scoreboardDisplaySlot = DisplaySlot.teamColorToSlot(team.getColor());
         if (scoreboardDisplaySlot != null) {
            Objective objectiveForSlot = scoreboard.getDisplayObjective(scoreboardDisplaySlot);
            if (objectiveForSlot != null) {
               return objectiveForSlot;
            }
         }
      }

      return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
   }

   private ScoreBoardHud.Entry[] getEntryArray(Objective scoreboardObjective, Font textRenderer) {
      NumberFormat numberFormatOr = scoreboardObjective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
      if (mc.level == null) {
         return new ScoreBoardHud.Entry[0];
      }

      Scoreboard scoreboard = mc.level.getScoreboard();
      return scoreboard.listPlayerScores(scoreboardObjective)
         .stream()
         .filter(scoreboardEntry -> !scoreboardEntry.isHidden())
         .sorted(McAccess.<java.util.Comparator<PlayerScoreEntry>>getStaticObject(Gui.class, "SCORE_DISPLAY_ORDER"))
         .limit(DEFAULT_LONG)
         .map(scoreboardEntry2 -> getEntry(scoreboard, numberFormatOr, textRenderer, scoreboardEntry2))
         .toArray(ScoreBoardHud.Entry[]::new);
   }

   private static ScoreBoardHud.Entry getEntry(Scoreboard scoreboard, NumberFormat numberFormat, Font textRenderer, PlayerScoreEntry scoreboardEntry) {
      PlayerTeam scoreHolderTeam = scoreboard.getPlayersTeam(scoreboardEntry.owner());
      MutableComponent text = PlayerTeam.formatNameForTeam(scoreHolderTeam, scoreboardEntry.ownerName());
      MutableComponent text2 = scoreboardEntry.formatValue(numberFormat);
      return new ScoreBoardHud.Entry(text, text2, textRenderer.width(text2));
   }

   private static ScoreBoardHud.Entry getEntry(Font textRenderer, String text, String text2) {
      MutableComponent text3 = Component.literal(text2);
      return new ScoreBoardHud.Entry(Component.literal(text), text3, textRenderer.width(text3));
   }

   private ScoreBoardHud.Entry2 getEntry2(Component text, ScoreBoardHud.Entry[] entryArray, Font textRenderer) {
      int width = textRenderer.width(text);
      int width2 = textRenderer.width(COLON_TEXT);
      boolean flag = !this.isValidSafe();
      int n = width;

      for (ScoreBoardHud.Entry entry : entryArray) {
         int width3 = textRenderer.width(entry.getName());
         if (flag && entry.getScoreWidth() > 0) {
            width3 += width2 + entry.getScoreWidth();
         }

         n = Math.max(n, width3);
      }

      return new ScoreBoardHud.Entry2(text, entryArray, n, width, width2);
   }

   private record Entry(Component name, Component score, int scoreWidth) {
      public Component getName() {
         return this.name;
      }

      public Component getScore() {
         return this.score;
      }

      public int getScoreWidth() {
         return this.scoreWidth;
      }
   }

   private record Entry2(Component title, ScoreBoardHud.Entry[] lines, int width, int titleWidth, int separatorWidth) {
      public Component getTitle() {
         return this.title;
      }

      public ScoreBoardHud.Entry[] getLines() {
         return this.lines;
      }

      public int getWidth() {
         return this.width;
      }

      public int getTitleWidth() {
         return this.titleWidth;
      }

      public int getSeparatorWidth() {
         return this.separatorWidth;
      }
   }
}
