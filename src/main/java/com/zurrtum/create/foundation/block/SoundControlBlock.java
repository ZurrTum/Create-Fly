package com.zurrtum.create.foundation.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

public interface SoundControlBlock {
    BlockSoundSet getSoundGroup(LevelReader level, BlockPos pos);
}
