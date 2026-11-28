package dev.southside.command.args;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.southside.utils.IMinecraft;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public class PlayerListEntryArgumentType implements ArgumentType<PlayerInfo> {
   private static final DynamicCommandExceptionType NO_SUCH_PLAYER = new DynamicCommandExceptionType(
      obj -> Component.literal("Player list entry with name " + obj + " doesn't exist.")
   );
   private static final Collection<String> EXAMPLES = List.of("cao_jia_hao");

   public static PlayerListEntryArgumentType create() {
      return new PlayerListEntryArgumentType();
   }

   public static PlayerInfo get(CommandContext<?> ctx) {
      return (PlayerInfo)ctx.getArgument("player", PlayerInfo.class);
   }

   public PlayerInfo parse(StringReader reader) throws CommandSyntaxException {
      String text = reader.readString();

      for (PlayerInfo playerListEntry : IMinecraft.mc.getConnection().getOnlinePlayers()) {
         if (playerListEntry.getProfile().name().equalsIgnoreCase(text)) {
            return playerListEntry;
         }
      }

      throw NO_SUCH_PLAYER.create(text);
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> ctx, SuggestionsBuilder builder) {
      return SharedSuggestionProvider.suggest(IMinecraft.mc.getConnection().getOnlinePlayers().stream().map(playerListEntry -> playerListEntry.getProfile().name()), builder);
   }

   public Collection<String> getExamples() {
      return EXAMPLES;
   }

   static {
      short s = -8310;
      short s2 = -9116;
   }
}
