package com.zurrtum.create.content.schematics;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllClientHandle;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.foundation.utility.CreatePaths;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

public class SchematicItem extends Item {

    private static final Logger LOGGER = LogUtils.getLogger();

    public SchematicItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(Level level, String schematic, String owner) {
        ItemStack blueprint = AllItems.SCHEMATIC.getDefaultInstance();

        blueprint.set(AllDataComponents.SCHEMATIC_DEPLOYED, false);
        blueprint.set(AllDataComponents.SCHEMATIC_OWNER, owner);
        blueprint.set(AllDataComponents.SCHEMATIC_FILE, schematic);
        blueprint.set(AllDataComponents.SCHEMATIC_ANCHOR, BlockPos.ZERO);
        blueprint.set(AllDataComponents.SCHEMATIC_ROTATION, Rotation.NONE);
        blueprint.set(AllDataComponents.SCHEMATIC_MIRROR, Mirror.NONE);

        writeSize(level, blueprint);
        return blueprint;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
        ItemStack stack,
        TooltipContext context,
        TooltipDisplay displayComponent,
        Consumer<Component> tooltip,
        TooltipFlag flagIn
    ) {
        if (stack.has(AllDataComponents.SCHEMATIC_FILE)) {
            tooltip.accept(Component.literal(ChatFormatting.GOLD + stack.get(AllDataComponents.SCHEMATIC_FILE)));
        } else {
            tooltip.accept(Component.translatable("create.schematic.invalid").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, displayComponent, tooltip, flagIn);
    }

    public static void writeSize(Level level, ItemStack blueprint) {
        StructureTemplate t = loadSchematic(level, blueprint);
        blueprint.set(AllDataComponents.SCHEMATIC_BOUNDS, t.getSize());
        SchematicInstances.clearHash(blueprint);
    }

    public static StructurePlaceSettings getSettings(ItemStack blueprint) {
        return getSettings(blueprint, true);
    }

    public static StructurePlaceSettings getSettings(ItemStack blueprint, boolean processNBT) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        settings.setRotation(blueprint.getOrDefault(AllDataComponents.SCHEMATIC_ROTATION, Rotation.NONE));
        settings.setMirror(blueprint.getOrDefault(AllDataComponents.SCHEMATIC_MIRROR, Mirror.NONE));
        if (processNBT) {
            settings.addProcessor(SchematicProcessor.INSTANCE);
        }
        return settings;
    }

    public static StructureTemplate loadSchematic(Level level, ItemStack blueprint) {
        String owner = blueprint.get(AllDataComponents.SCHEMATIC_OWNER);
        String schematic = blueprint.get(AllDataComponents.SCHEMATIC_FILE);

        if (owner == null || schematic == null || !schematic.endsWith(".nbt")) {
            return StructureTemplate.EMPTY;
        }

        Path dir;
        Path file;

        boolean clientSide = level.isClientSide();
        if (!clientSide) {
            dir = CreatePaths.UPLOADED_SCHEMATICS_DIR;
            file = Paths.get(owner, schematic);
        } else {
            dir = CreatePaths.SCHEMATICS_DIR;
            file = Paths.get(schematic);
        }

        Path path = dir.resolve(file).normalize();
        if (!path.startsWith(dir)) {
            return StructureTemplate.EMPTY;
        }

        try (DataInputStream stream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(path,
            StandardOpenOption.READ
        ))))) {
            CompoundTag nbt = NbtIo.read(stream, NbtAccounter.create(0x20000000L));
            CompoundTag updated = updateToCurrentVersion(nbt, clientSide, dir, path);
            return StructureTemplate.load(level.holderLookup(Registries.BLOCK), updated);
        } catch (IOException e) {
            LOGGER.warn("Failed to read schematic", e);
            return StructureTemplate.EMPTY;
        }
    }

    private static CompoundTag updateToCurrentVersion(CompoundTag nbt, boolean clientSide, Path dir, Path file) {
        int currentVersion = SharedConstants.getCurrentVersion().dataVersion().version();
        int fromVersion = NbtUtils.getDataVersion(nbt, currentVersion);
        if (currentVersion == fromVersion || nbt.contains("SkipUpdate")) {
            return nbt;
        }
        String prefix = dir.relativize(file).toString();
        prefix = prefix.substring(0, prefix.length() - 4);
        CompoundTag updated = DataFixTypes.STRUCTURE.update(
            DataFixers.getDataFixer(),
            nbt,
            fromVersion,
            currentVersion
        );
        if (updated != nbt) {
            Path backups =
                clientSide ? CreatePaths.SCHEMATICS_BACKUPS_DIR : CreatePaths.UPLOADED_SCHEMATICS_BACKUPS_DIR;
            try {
                int index = 0;
                Path target;
                do {
                    target = backups.resolve(prefix + (index == 0 ? "" : "_" + index) + ".nbt");
                    index++;
                } while (Files.exists(target));
                Files.createDirectories(target.getParent());
                Files.move(file, target);
                try (OutputStream out = Files.newOutputStream(file, StandardOpenOption.CREATE)) {
                    NbtIo.writeCompressed(NbtUtils.addDataVersion(updated, currentVersion), out);
                }
                return updated;
            } catch (Exception _) {
            }
        }
        nbt.putBoolean("SkipUpdate", true);
        try (OutputStream out = Files.newOutputStream(file)) {
            NbtIo.writeCompressed(nbt, out);
        } catch (Exception _) {
        }
        return nbt;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && !onItemUse(context.getPlayer(), context.getHand())) {
            return super.useOn(context);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level worldIn, Player playerIn, InteractionHand handIn) {
        if (!onItemUse(playerIn, handIn)) {
            return super.use(worldIn, playerIn, handIn);
        }
        return InteractionResult.SUCCESS;
    }

    private boolean onItemUse(Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown() || hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        if (!player.getItemInHand(hand).has(AllDataComponents.SCHEMATIC_FILE)) {
            return false;
        }
        if (!player.level().isClientSide()) {
            return true;
        }
        AllClientHandle.INSTANCE.openSchematicEditScreen();
        return true;
    }
}
