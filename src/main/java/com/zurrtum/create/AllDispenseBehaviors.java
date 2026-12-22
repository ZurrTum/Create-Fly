package com.zurrtum.create;

import com.zurrtum.create.content.contraptions.mounted.PlaceMinecartContraptionDispenseBehavior;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.List;

import static com.zurrtum.create.Create.MOD_ID;

public class AllDispenseBehaviors {
    public static final ResourceKey<List<DispenseBehavior>> MINECART_CONTRAPTION = ResourceKey.create(
        Registries.DISPENSE_BEHAVIOR,
        Identifier.fromNamespaceAndPath(MOD_ID, "minecart_contraption")
    );

    public static void register() {
        Registry.register(
            BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE,
            Identifier.fromNamespaceAndPath(MOD_ID, "place_minecart_contraption"),
            PlaceMinecartContraptionDispenseBehavior.MAP_CODEC
        );
    }
}
