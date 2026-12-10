package com.zurrtum.create.content.kinetics.deployer;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jspecify.annotations.Nullable;

public class DeployerMovingInteraction extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(
        Player player,
        InteractionHand activeHand,
        BlockPos localPos,
        AbstractContraptionEntity contraptionEntity
    ) {
        MutablePair<StructureBlockInfo, @Nullable MovementContext> actor = contraptionEntity.getContraption()
            .getActorAt(localPos);
        if (actor == null || actor.right == null) {
            return false;
        }

        MovementContext ctx = actor.right;
        ItemStack heldStack = player.getItemInHand(activeHand);
        if (heldStack.is(AllItems.WRENCH)) {
            Mode mode = ctx.blockEntityData.read("Mode", Mode.CODEC).orElse(Mode.PUNCH);
            ctx.blockEntityData.store("Mode", Mode.CODEC, mode == Mode.PUNCH ? Mode.USE : Mode.PUNCH);

        } else {
            if (ctx.world.isClientSide()) {
                return true; // we'll try again on the server side
            }
            DeployerPlayer fake = DeployerMovementBehaviour.getPlayer(ctx);
            if (fake == null) {
                return false;
            }

            ServerPlayer serverPlayer = fake.cast();
            ItemStack deployerItem = serverPlayer.getMainHandItem();
            player.setItemInHand(activeHand, deployerItem.copy());
            serverPlayer.setItemInHand(InteractionHand.MAIN_HAND, heldStack.copy());
            if (heldStack.isEmpty()) {
                ctx.blockEntityData.remove("HeldItem");
                ctx.data.remove("HeldItem");
            } else {
                RegistryOps<Tag> ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
                ctx.blockEntityData.store("HeldItem", ItemStack.CODEC, ops, heldStack);
                ctx.data.store("HeldItem", ItemStack.CODEC, ops, heldStack);
            }
        }
        return true;
    }
}
