package com.zurrtum.create.mixin;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.kinetics.fan.processing.FanProcessingTypeRegistry;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import net.minecraft.core.registries.Registries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class BuiltinRegistryBuilderMixin {
    @Shadow
    @Final
    private WritableRegistry<WritableRegistry<?>> registry;

    @Unique
    private boolean create$isMainRegistry() {
        return registry.key().identifier().equals(Registries.ROOT_REGISTRY_NAME);
    }

    @Inject(method = "freeze()V", at = @At("HEAD"))
    private void onInitialize(CallbackInfo ci) {
        if (create$isMainRegistry() && !FabricLoader.getInstance().isModLoaded("fabric-api")) {
            Create.register();
        }
    }

    @Inject(method = "freeze()V", at = @At("TAIL"))
    private void afterFreeze(CallbackInfo ci) {
        if (create$isMainRegistry()) {
            ArmInteractionPointType.register();
            FanProcessingTypeRegistry.register();
        }
    }
}
