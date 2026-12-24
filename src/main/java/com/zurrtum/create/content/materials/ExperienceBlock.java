package com.zurrtum.create.content.materials;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import com.zurrtum.create.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.zurrtum.create.Create.MOD_ID;

public class ExperienceBlock extends Block {
    public static final ResourceKey<BlockSoundSet> SOUND = ResourceKey.create(
        Registries.BLOCK_SOUND_SET,
        Identifier.fromNamespaceAndPath(MOD_ID, "experience_block")
    );

    public ExperienceBlock(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRand) {
        if (pRand.nextInt(5) != 0) {
            return;
        }
        Vec3 vec3 = VecHelper.clampComponentWise(VecHelper.offsetRandomly(Vec3.ZERO, pRand, 0.75f), 0.55f)
            .add(VecHelper.getCenterOf(pPos));
        pLevel.addParticle(
            ParticleTypes.END_ROD,
            vec3.x,
            vec3.y,
            vec3.z,
            pRand.nextGaussian() * 0.005D,
            pRand.nextGaussian() * 0.005D,
            pRand.nextGaussian() * 0.005D
        );
    }
}
