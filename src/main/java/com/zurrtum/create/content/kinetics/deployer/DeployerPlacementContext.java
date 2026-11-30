package com.zurrtum.create.content.kinetics.deployer;

import com.zurrtum.create.foundation.item.CustomBlockPlaceContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

public class DeployerPlacementContext extends CustomBlockPlaceContext {
    public DeployerPlacementContext(Player player, InteractionHand hand, BlockHitResult hitResult) {
        super(player.level(), player, hand, player.getItemInHand(hand), hitResult);
    }

    @Override
    public boolean canPlace() {
        return replaceClicked;
    }
}
