package com.zurrtum.create.mixin;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.foundation.item.CustomBlockPlaceContext;
import com.zurrtum.create.foundation.item.ItemPlacementSoundContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockItem.class)
public class BlockItemMixin {
    @WrapOperation(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "NEW", target = "(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/item/context/BlockPlaceContext;"))
    private BlockPlaceContext replaceContext(UseOnContext context, Operation<BlockPlaceContext> original) {
        if (context instanceof CustomBlockPlaceContext placementContext) {
            return placementContext;
        }
        return original.call(context);
    }

    @WrapOperation(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getSounds(Lnet/minecraft/world/level/LevelReader;)Lnet/minecraft/world/level/block/sounds/BlockSoundSet;"))
    private BlockSoundSet replaceSounds(
        BlockState instance,
        LevelReader level,
        Operation<BlockSoundSet> original,
        @Local(argsOnly = true) BlockPlaceContext placeContext
    ) {
        BlockSoundSet sounds = original.call(instance, level);
        return placeContext instanceof ItemPlacementSoundContext context ? context.replaceSounds(sounds) : sounds;
    }
}
