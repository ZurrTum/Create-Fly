package com.zurrtum.create;

import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.serialization.Codec;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsNetworkSavedData;
import com.zurrtum.create.content.trains.RailwaySavedData;
import com.zurrtum.create.datafix.fixes.CustomSavedDataType;
import com.zurrtum.create.datafix.fixes.References;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.function.Supplier;

import static com.zurrtum.create.Create.MOD_ID;

public class AllSavedDataType {
    public static final SavedDataType<LogisticsNetworkSavedData> LOGISTICS = register(
        "logistics",
        LogisticsNetworkSavedData::new,
        LogisticsNetworkSavedData.CODEC,
        References.LOGISTICS
    );
    public static final SavedDataType<RailwaySavedData> TRACKS = register(
        "tracks",
        RailwaySavedData::new,
        RailwaySavedData.CODEC,
        References.TRACKS
    );

    private static <T extends SavedData> SavedDataType<T> register(
        String name,
        Supplier<T> constructor,
        Codec<T> codec,
        TypeReference typeReference
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, name);
        return register(id, constructor, codec, typeReference);
    }

    @SuppressWarnings("DataFlowIssue")
    public static <T extends SavedData> SavedDataType<T> register(
        Identifier id,
        Supplier<T> constructor,
        Codec<T> codec,
        TypeReference typeReference
    ) {
        SavedDataType<T> type = new SavedDataType<>(id, constructor, codec, null);
        ((CustomSavedDataType) (Object) type).create$setTypeReference(typeReference);
        return type;
    }

    public static void register() {
    }
}
