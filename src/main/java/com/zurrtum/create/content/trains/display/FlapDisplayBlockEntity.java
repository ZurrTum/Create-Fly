package com.zurrtum.create.content.trains.display;

import com.zurrtum.create.catnip.math.MathHelper;
import com.zurrtum.create.AllBlockEntityTypes;
import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.api.behaviour.display.DisplayHolder;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.foundation.utility.DynamicComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FlapDisplayBlockEntity extends KineticBlockEntity implements DisplayHolder {

    public @Nullable List<FlapDisplayLayout> lines;
    public boolean isController;
    public boolean isRunning;
    public int xSize, ySize;
    public @Nullable DyeColor[] colour;
    public boolean[] glowingLines;
    public boolean[] manualLines;
    private @Nullable CompoundTag displayLink;

    public FlapDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(AllBlockEntityTypes.FLAP_DISPLAY, pos, state);
        setLazyTickRate(10);
        isController = false;
        xSize = 1;
        ySize = 1;
        colour = new DyeColor[2];
        manualLines = new boolean[2];
        glowingLines = new boolean[2];
    }

    @Override
    @Nullable
    public CompoundTag getDisplayLinkData() {
        return displayLink;
    }

    @Override
    public void setDisplayLinkData(@Nullable CompoundTag data) {
        displayLink = data;
    }

    @Override
    public void initialize() {
        super.initialize();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        updateControllerStatus();
    }

    public void updateControllerStatus() {
        if (level.isClientSide()) {
            return;
        }

        BlockState blockState = getBlockState();
        if (!(blockState.getBlock() instanceof FlapDisplayBlock)) {
            return;
        }

        Direction leftDirection = blockState.getValue(FlapDisplayBlock.HORIZONTAL_FACING).getClockWise();
        boolean shouldBeController = !blockState.getValue(FlapDisplayBlock.UP) && level.getBlockState(worldPosition.relative(
            leftDirection)) != blockState;

        int newXSize = 1;
        int newYSize = 1;

        if (shouldBeController) {
            for (int xOffset = 1; xOffset < 32; xOffset++) {
                if (level.getBlockState(worldPosition.relative(leftDirection.getOpposite(), xOffset)) != blockState) {
                    break;
                }
                newXSize++;
            }
            for (int yOffset = 0; yOffset < 32; yOffset++) {
                if (!level.getBlockState(worldPosition.relative(Direction.DOWN, yOffset))
                    .getValueOrElse(FlapDisplayBlock.DOWN, false)) {
                    break;
                }
                newYSize++;
            }
        }

        if (isController == shouldBeController && newXSize == xSize && newYSize == ySize) {
            return;
        }

        isController = shouldBeController;
        xSize = newXSize;
        ySize = newYSize;
        colour = Arrays.copyOf(colour, ySize * 2);
        glowingLines = Arrays.copyOf(glowingLines, ySize * 2);
        manualLines = new boolean[ySize * 2];
        lines = null;
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        isRunning = super.isSpeedRequirementFulfilled();
        if ((!level.isClientSide() || !isRunning) && !isVirtual()) {
            return;
        }
        int activeFlaps = 0;
        boolean instant = Math.abs(getSpeed()) > 128;
        for (FlapDisplayLayout line : lines) {
            for (FlapDisplaySection section : line.getSections()) {
                activeFlaps += section.tick(instant, level.getRandom());
            }
        }
        if (activeFlaps == 0) {
            return;
        }

        float volume = MathHelper.clamp(activeFlaps / 20.0f, 0.25f, 1.5f);
        float bgVolume = MathHelper.clamp(activeFlaps / 40.0f, 0.25f, 1.0f);
        BlockPos middle = worldPosition.relative(getDirection().getClockWise(), xSize / 2)
            .relative(Direction.DOWN, ySize / 2);
        AllSoundEvents.SCROLL_VALUE.playAt(level, middle, volume, 0.56f, false);
        level.playLocalSound(
            middle.getX(),
            middle.getY(),
            middle.getZ(),
            SoundEvents.CALCITE.hitSound().orElseThrow().value(),
            SoundSource.BLOCKS,
            0.35f * bgVolume,
            1.95f,
            false
        );
    }

    @Override
    public boolean isNoisy() {
        return false;
    }

    @Override
    public boolean isSpeedRequirementFulfilled() {
        return isRunning;
    }

    public void applyTextManually(int lineIndex, @Nullable Component componentText) {
        List<FlapDisplayLayout> lines = getLines();
        if (lineIndex >= lines.size()) {
            return;
        }

        FlapDisplayLayout layout = lines.get(lineIndex);
        if (!layout.isLayout("Default")) {
            layout.loadDefault(getMaxCharCount());
        }
        List<FlapDisplaySection> sections = layout.getSections();

        FlapDisplaySection flapDisplaySection = sections.getFirst();
        if (componentText == null) {
            manualLines[lineIndex] = false;
            flapDisplaySection.setText(CommonComponents.EMPTY);
            notifyUpdate();
            return;
        }

        manualLines[lineIndex] = true;
        Component text =
            isVirtual() ? componentText : DynamicComponent.parseCustomText(level, worldPosition, componentText);
        flapDisplaySection.setText(text);
        if (isVirtual()) {
            flapDisplaySection.refresh(true);
        } else {
            notifyUpdate();
        }
    }

    public void setColour(int lineIndex, DyeColor color) {
        colour[lineIndex] = color == DyeColor.WHITE ? null : color;
        notifyUpdate();
    }

    public void setGlowing(int lineIndex) {
        glowingLines[lineIndex] = true;
        notifyUpdate();
    }

    public List<FlapDisplayLayout> getLines() {
        if (lines == null) {
            initDefaultSections();
        }
        return lines;
    }

    public void initDefaultSections() {
        lines = new ArrayList<>();
        for (int i = 0; i < ySize * 2; i++) {
            lines.add(new FlapDisplayLayout(getMaxCharCount()));
        }
    }

    public int getMaxCharCount() {
        return getMaxCharCount(0);
    }

    public int getMaxCharCount(int gaps) {
        return (int) ((xSize * 16.0f - 2.0f - 4.0f * gaps) / 3.5f);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        writeDisplayLink(view);

        view.putBoolean("Controller", isController);
        view.putInt("XSize", xSize);
        view.putInt("YSize", ySize);

        for (int j = 0; j < manualLines.length; j++) {
            if (manualLines[j]) {
                view.putBoolean("CustomLine" + j, true);
            }
        }

        for (int j = 0; j < glowingLines.length; j++) {
            if (glowingLines[j]) {
                view.putBoolean("GlowingLine" + j, true);
            }
        }

        for (int j = 0; j < colour.length; j++) {
            if (colour[j] != null) {
                view.store("Dye" + j, DyeColor.CODEC, colour[j]);
            }
        }

        List<FlapDisplayLayout> lines = getLines();
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).write(view.child("Display" + i));
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        readDisplayLink(view);
        boolean wasActive = isController;
        int prevX = xSize;
        int prevY = ySize;

        isController = view.getBooleanOr("Controller", false);
        xSize = view.getIntOr("XSize", 0);
        ySize = view.getIntOr("YSize", 0);

        manualLines = new boolean[ySize * 2];
        for (int i = 0; i < ySize * 2; i++) {
            manualLines[i] = view.getBooleanOr("CustomLine" + i, false);
        }

        glowingLines = new boolean[ySize * 2];
        for (int i = 0; i < ySize * 2; i++) {
            glowingLines[i] = view.getBooleanOr("GlowingLine" + i, false);
        }

        colour = new DyeColor[ySize * 2];
        for (int i = 0; i < ySize * 2; i++) {
            colour[i] = view.read("Dye" + i, DyeColor.CODEC).orElse(null);
        }

        if (clientPacket && wasActive != isController || prevX != xSize || prevY != ySize) {
            invalidateRenderBoundingBox();
            lines = null;
        }

        List<FlapDisplayLayout> lines = getLines();
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).read(view.childOrEmpty("Display" + i));
        }
    }

    public int getLineIndexAt(double yCoord) {
        return (int) MathHelper.clamp(Math.floor(2 * (worldPosition.getY() - yCoord + 1)), 0, ySize * 2);
    }

    @Nullable
    public FlapDisplayBlockEntity getController() {
        if (isController) {
            return this;
        }

        BlockState blockState = getBlockState();
        if (!(blockState.getBlock() instanceof FlapDisplayBlock)) {
            return null;
        }

        BlockPos.MutableBlockPos pos = getBlockPos().mutable();
        Direction side = blockState.getValue(FlapDisplayBlock.HORIZONTAL_FACING).getClockWise();

        for (int i = 0; i < 64; i++) {
            BlockState other = level.getBlockState(pos);

            if (other.getValueOrElse(FlapDisplayBlock.UP, false)) {
                pos.move(Direction.UP);
                continue;
            }

            if (!level.getBlockState(pos.relative(side)).getValueOrElse(FlapDisplayBlock.UP, true)) {
                pos.move(side);
                continue;
            }

            BlockEntity found = level.getBlockEntity(pos);
            if (found instanceof FlapDisplayBlockEntity flap && flap.isController) {
                return flap;
            }

            break;
        }

        return null;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        AABB aabb = new AABB(worldPosition);
        if (!isController) {
            return aabb;
        }
        Vec3i normal = getDirection().getClockWise().getUnitVec3i();
        return aabb.expandTowards(normal.getX() * xSize, -ySize, normal.getZ() * xSize);
    }

    public Direction getDirection() {
        return getBlockState().getValueOrElse(FlapDisplayBlock.HORIZONTAL_FACING, Direction.SOUTH).getOpposite();
    }

    public boolean isLineGlowing(int line) {
        return glowingLines[line];
    }

}
