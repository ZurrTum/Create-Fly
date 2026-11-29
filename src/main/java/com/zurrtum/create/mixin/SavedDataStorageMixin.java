package com.zurrtum.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.DSL.TypeReference;
import com.mojang.datafixers.DataFixer;
import com.mojang.serialization.Dynamic;
import com.zurrtum.create.datafix.fixes.CustomSavedDataType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

@Mixin(SavedDataStorage.class)
public class SavedDataStorageMixin {
    @Unique
    private static final ScopedValue<TypeReference> SCOPED_VALUE = ScopedValue.newInstance();

    @Shadow
    @Final
    private DataFixer fixerUpper;

    @WrapOperation(method = "readSavedData(Lnet/minecraft/world/level/saveddata/SavedDataType;)Lnet/minecraft/world/level/saveddata/SavedData;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/SavedDataStorage;readTagFromDisk(Ljava/nio/file/Path;Lnet/minecraft/util/datafix/DataFixTypes;I)Lnet/minecraft/nbt/CompoundTag;"))
    private CompoundTag storeTypeReference(
        SavedDataStorage instance,
        Path dataFile,
        DataFixTypes type,
        int newVersion,
        Operation<CompoundTag> original,
        @Local(argsOnly = true) SavedDataType<?> dataType
    ) {
        if (type == null) {
            TypeReference typeReference = ((CustomSavedDataType) (Object) dataType).create$getTypeReference();
            if (typeReference != null) {
                return ScopedValue.where(SCOPED_VALUE, typeReference)
                    .call(() -> original.call(instance, dataFile, type, newVersion));
            }
        }
        return original.call(instance, dataFile, type, newVersion);
    }

    @Inject(method = "readTagFromDisk(Ljava/nio/file/Path;Lnet/minecraft/util/datafix/DataFixTypes;I)Lnet/minecraft/nbt/CompoundTag;", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;update(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;"), cancellable = true)
    private void update(
        Path dataFile,
        DataFixTypes type,
        int newVersion,
        CallbackInfoReturnable<CompoundTag> cir,
        @Local(name = "tag") CompoundTag tag,
        @Local(name = "version") int version
    ) {
        if (type == null && SCOPED_VALUE.isBound()) {
            Dynamic<Tag> input = new Dynamic<>(NbtOps.INSTANCE, tag);
            Tag updated = fixerUpper.update(SCOPED_VALUE.get(), input, version, newVersion).getValue();
            cir.setReturnValue((CompoundTag) updated);
        }
    }
}
