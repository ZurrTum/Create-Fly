package com.zurrtum.create.client.mixin;

import net.minecraft.commands.SuggestionBox;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.brigadier.Command;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.infrastructure.command.ClientCommand;
import com.zurrtum.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.SignableCommand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @WrapOperation(method = "sendCommand(Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/SuggestionBox$Result;signables()Lnet/minecraft/network/chat/SignableCommand;"))
    private SignableCommand<?> parseCommand(
        SuggestionBox.Result result,
        Operation<SignableCommand<?>> original,
        @Local(argsOnly = true) String commandString
    ) {
        if ((Command<?>) result.parseResults().getContext().getCommand() instanceof ClientCommand clientCommand) {
            clientCommand.runClient(result.parseResults(), commandString);
            return null;
        }
        return original.call(result);
    }

    @Inject(method = "sendCommand(Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/SignableCommand;arguments()Ljava/util/List;"), cancellable = true)
    private void checkCommand(CallbackInfo ci, @Local SignableCommand<?> signableCommand) {
        if (signableCommand == null) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "lambda$handleBlockEntityData$0(Lnet/minecraft/network/protocol/game/ClientboundBlockEntityDataPacket;Lnet/minecraft/world/level/block/entity/BlockEntity;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadWithComponents(Lnet/minecraft/world/level/storage/ValueInput;)V"))
    private void onDataPacket(BlockEntity blockEntity, ValueInput input, Operation<Void> original) {
        if (blockEntity instanceof SyncedBlockEntity syncedBlockEntity) {
            syncedBlockEntity.onDataPacket(input);
        } else {
            original.call(blockEntity, input);
        }
    }
}
