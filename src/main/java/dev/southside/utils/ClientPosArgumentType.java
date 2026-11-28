package dev.southside.utils;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.world.phys.Vec3;

public class ClientPosArgumentType implements ArgumentType<Vec3> {
   public static final Collection<String> collection;
   public static final Minecraft mc;
   private static final long a = 4771457216995655712L;

   public static ClientPosArgumentType getClientPosArgumentType() {
      return new ClientPosArgumentType();
   }

   public static Vec3 computePosition(CommandContext<?> ctx, String text) {
      return (Vec3)ctx.getArgument(text, Vec3.class);
   }

   public Vec3 parse(StringReader reader) throws CommandSyntaxException {
      int cursor = reader.getCursor();
      WorldCoordinate coordinateArgument = WorldCoordinate.parseInt(reader);
      performAction(reader, cursor);
      WorldCoordinate coordinateArgument2 = WorldCoordinate.parseInt(reader);
      performAction(reader, cursor);
      WorldCoordinate coordinateArgument3 = WorldCoordinate.parseInt(reader);
      return new Vec3(coordinateArgument.get(mc.player.getX()), coordinateArgument2.get(mc.player.getY()), coordinateArgument3.get(mc.player.getZ()));
   }

   private static void performAction(StringReader reader, int n) throws CommandSyntaxException {
      if (reader.canRead() && reader.peek() == (int)a) {
         reader.skip();
      } else {
         reader.setCursor(n);
         throw Vec3Argument.ERROR_NOT_COMPLETE.createWithContext(reader);
      }
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> ctx, SuggestionsBuilder builder) {
      if (ctx.getSource() instanceof SharedSuggestionProvider commandSource) {
         Collection blockPositionSuggestions = commandSource.getRelevantCoordinates();
         return SharedSuggestionProvider.suggestCoordinates(builder.getRemaining(), blockPositionSuggestions, builder, Commands.createValidator(this::parse));
      } else {
         return Suggestions.empty();
      }
   }

   static {
      collection = Arrays.asList("0 0 0", "~ ~ ~", "~0.5 ~1 ~-5");
      mc = Minecraft.getInstance();
   }
}
