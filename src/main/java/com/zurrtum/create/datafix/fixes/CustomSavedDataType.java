package com.zurrtum.create.datafix.fixes;

import com.mojang.datafixers.DSL.TypeReference;
import org.jspecify.annotations.Nullable;

public interface CustomSavedDataType {
    void create$setTypeReference(TypeReference typeReference);

    @Nullable TypeReference create$getTypeReference();
}
