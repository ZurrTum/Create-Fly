package com.zurrtum.create.mixin;

import com.mojang.datafixers.DSL.TypeReference;
import com.zurrtum.create.datafix.fixes.CustomSavedDataType;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SavedDataType.class)
public class SavedDataTypeMixin implements CustomSavedDataType {
    @Unique
    private @Nullable TypeReference typeReference;

    @Override
    public void create$setTypeReference(@NonNull TypeReference typeReference) {
        this.typeReference = typeReference;
    }

    @Override
    public @Nullable TypeReference create$getTypeReference() {
        return typeReference;
    }
}
