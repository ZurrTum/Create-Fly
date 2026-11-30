package com.zurrtum.create.foundation.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public class CustomBlockPlaceContext extends BlockPlaceContext {
    public CustomBlockPlaceContext(
        Level level,
        @Nullable Player player,
        InteractionHand hand,
        ItemStack itemStackInHand,
        BlockHitResult hitResult
    ) {
        super(level, player, hand, itemStackInHand, hitResult);
    }

    public CustomBlockPlaceContext(UseOnContext context) {
        super(context);
    }

    public CustomBlockPlaceContext(
        Player player,
        InteractionHand hand,
        ItemStack itemInHand,
        BlockHitResult hitResult
    ) {
        super(player, hand, itemInHand, hitResult);
    }
}
