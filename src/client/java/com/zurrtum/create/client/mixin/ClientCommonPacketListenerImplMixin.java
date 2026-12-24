package com.zurrtum.create.client.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.zurrtum.create.client.flywheel.impl.FlwCommands;
import com.zurrtum.create.client.infrastructure.command.AllCommands;
import com.zurrtum.create.client.ponder.command.PonderCommands;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientSuggestionContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerImplMixin {
    @Shadow
    protected SuggestionBox commandSuggestions;

    @SuppressWarnings("unchecked")
    @Inject(method = "handleCommands(Lnet/minecraft/network/protocol/game/ClientboundCommandsPacket;)V", at = @At("TAIL"))
    private void addCommand(ClientboundCommandsPacket packet, CallbackInfo ci) {
        // The client only ever parses with a ClientSuggestionContext
        CommandDispatcher<ClientSuggestionContext> dispatcher =
            (CommandDispatcher<ClientSuggestionContext>) (CommandDispatcher<?>) commandSuggestions.dispatcher;
        FlwCommands.registerClientCommands(dispatcher);
        PonderCommands.registerClient(dispatcher);
        AllCommands.registerClient(dispatcher);
    }
}
