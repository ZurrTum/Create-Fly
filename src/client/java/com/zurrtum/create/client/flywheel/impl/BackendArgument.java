package com.zurrtum.create.client.flywheel.impl;

import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.SerializableArgument;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.zurrtum.create.client.flywheel.api.backend.Backend;
import com.zurrtum.create.client.flywheel.lib.util.ResourceUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public class BackendArgument implements SerializableArgument.ContextFree<Backend> {
    private static final List<String> EXAMPLES = List.of("off", "flywheel:off", "instancing");

    private static final DynamicCommandExceptionType ERROR_UNKNOWN_BACKEND = new DynamicCommandExceptionType(arg -> {
        return Component.translatable("argument.flywheel_backend.id.unknown", arg);
    });

    public static final BackendArgument INSTANCE = new BackendArgument();
    public static final SerializableArgument.Type<BackendArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

    @Override
    public SerializableArgument.Type<BackendArgument> type() {
        return TYPE;
    }

    @Override
    public Backend parse(StringReader reader) throws CommandSyntaxException {
        Identifier id = ResourceUtil.readFlywheelDefault(reader);
        Backend backend = Backend.REGISTRY.get(id);

        if (backend == null) {
            throw ERROR_UNKNOWN_BACKEND.createWithContext(reader, id.toString());
        }

        return backend;
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(
        CommandContext<? extends SuggestionContext> context,
        SuggestionsBuilder builder
    ) {
        String input = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Identifier id : Backend.REGISTRY.getAllIds()) {
            String idStr = id.toString();
            if (SuggestionContext.matchesSubStr(input, idStr) || SuggestionContext.matchesSubStr(
                input,
                id.getPath()
            )) {
                builder.suggest(idStr);
            }
        }
        return builder.buildFuture();
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }
}
