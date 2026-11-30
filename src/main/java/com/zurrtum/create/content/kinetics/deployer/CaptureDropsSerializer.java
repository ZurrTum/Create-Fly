package com.zurrtum.create.content.kinetics.deployer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class CaptureDropsSerializer implements EntityDataSerializer<Optional<List<ItemStack>>> {
    private @Nullable StreamCodec<? super RegistryFriendlyByteBuf, Optional<List<ItemStack>>> codec;

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, Optional<List<ItemStack>>> codec() {
        if (codec != null) {
            return codec;
        }
        return codec = ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs::optional);
    }

    @Override
    public Optional<List<ItemStack>> copy(Optional<List<ItemStack>> value) {
        return value;
    }
}
