package io.github.technicfan.mpriscustomhud;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import io.github.technicfan.mpriscustomhud.mpris.PlayerManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.concurrent.CompletableFuture;

public class PlayerSuggestionProvider implements SuggestionProvider<FabricClientCommandSource> {
    @Override
    public CompletableFuture<Suggestions> getSuggestions(
            CommandContext<FabricClientCommandSource> context, SuggestionsBuilder builder) {
        builder.suggest("None");

        PlayerManager.getAvailablePlayers().forEach(name -> {
            builder.suggest(name);
        });

        return builder.buildFuture();
    }
}
