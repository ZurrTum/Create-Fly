package com.zurrtum.create.client.infrastructure.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.multiplayer.ClientSuggestionContext;

public class AllCommands {
    public static void registerClient(CommandDispatcher<ClientSuggestionContext> dispatcher) {
        LiteralArgumentBuilder<ClientSuggestionContext> command = ClientCommand.literal("create");
        command.then(ToggleDebugCommand.register()).then(OverlayConfigCommand.register())
            .then(ClientCommand.literal("util").then(ClearBufferCacheCommand.register())
                .then(CameraDistanceCommand.register()).then(CameraAngleCommand.register()));
        dispatcher.register(command);
    }
}
