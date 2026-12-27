package com.zurrtum.create.client.mixin;

import com.zurrtum.create.client.Create;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltinRegistryBuilder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltinRegistryBuilder.class)
public class ClientRegistryBuilderMixin {
    @Shadow
    @Final
    private WritableRegistry<WritableRegistry<?>> registry;

    // Without Fabric API the client registries freeze before client entrypoints run
    @Inject(method = "freeze()V", at = @At("HEAD"))
    private void registerClientContent(CallbackInfo ci) {
        if (!com.zurrtum.create.Create.Lazy && registry.key().identifier().equals(ClientRegistries.ROOT_REGISTRY_NAME)) {
            Create.registerClientContent();
        }
    }
}
