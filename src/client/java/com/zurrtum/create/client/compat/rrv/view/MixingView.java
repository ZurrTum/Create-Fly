package com.zurrtum.create.client.compat.rrv.view;

import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotBuilder;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.compat.rrv.CreateView;
import com.zurrtum.create.client.compat.rrv.category.MixingCategory;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.render.BasinBlazeBurnerRenderState;
import com.zurrtum.create.client.foundation.gui.render.MixingBasinRenderState;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import com.zurrtum.create.content.kinetics.mixer.MixingRecipe;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.recipe.HeatCondition;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.recipe.SizedIngredient;
import com.zurrtum.create.foundation.fluid.FluidIngredient;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MixingView extends CreateView {
    private final Identifier id;
    private final List<SlotContent> results;
    private final FloatList chances;
    private final List<SlotContent> ingredients;
    private final HeatCondition heat;
    private final @Nullable SlotContent burner;
    private final @Nullable SlotContent cake;

    public MixingView(Identifier id, MixingRecipe recipe) {
        this.id = id;
        List<ProcessingOutput> results = recipe.results();
        List<FluidStack> fluidResults = recipe.fluidResults();
        int size = results.size();
        int fluidSize = fluidResults.size();
        this.results = new ArrayList<>(size + fluidSize);
        chances = new FloatArrayList(size);
        for (int i = 0; i < size; i++) {
            ProcessingOutput result = results.get(i);
            this.results.add(SlotContent.of(result.create()));
            chances.add(result.chance());
        }
        for (int i = 0; i < fluidSize; i++) {
            this.results.add(createSlot(fluidResults.get(i)));
        }
        List<SizedIngredient> ingredients = recipe.ingredients();
        List<FluidIngredient> fluidIngredients = recipe.fluidIngredients();
        size = ingredients.size();
        fluidSize = fluidIngredients.size();
        this.ingredients = new ArrayList<>(size + fluidSize);
        for (int i = 0; i < size; i++) {
            this.ingredients.add(createSlot(ingredients.get(i)));
        }
        for (int i = 0; i < fluidSize; i++) {
            this.ingredients.add(createSlot(fluidIngredients.get(i)));
        }
        heat = recipe.heat();
        burner = heat.testBlazeBurner(BlazeBurnerBlock.HeatLevel.NONE) ? null : SlotContent.of(AllItems.BLAZE_BURNER);
        cake = heat.testBlazeBurner(BlazeBurnerBlock.HeatLevel.KINDLED) ? null : SlotContent.of(AllItems.BLAZE_CAKE);
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public ReliableClientRecipeType getType() {
        return MixingCategory.INSTANCE;
    }

    @Override
    public List<SlotContent> getIngredients() {
        return ingredients;
    }

    @Override
    public List<SlotContent> getResults() {
        return results;
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        for (int i = 0, size = ingredients.size(), xOffset = size < 3 ? 8 + (3 - size) * 19 / 2 : 8, yOffset =
             size <= 9 ? 51 : 60; i < size; i++) {
            builder.addItemSlot(xOffset + i % 3 * 19, yOffset - i / 3 * 19).bindSlot(ingredients.get(i))
                .addSlotBackground(SLOT);
        }
        int allSize = results.size();
        int size = chances.size();
        int y = allSize <= 4 ? 51 : 60;
        int i = 0;
        if (allSize == size) {
            for (int end = size - 1; i < end; i++) {
                bindChanceSlot(
                    addOutputSlot(builder, y, i),
                    chances.getFloat(i)
                );
            }
            bindChanceSlot(
                addLastOutputSlot(builder, y, i),
                chances.getFloat(i)
            );
        } else {
            for (; i < size; i++) {
                bindChanceSlot(
                    addOutputSlot(builder, y, i),
                    chances.getFloat(i)
                );
            }
            for (int end = allSize - 1; i < end; i++) {
                addOutputSlot(builder, y, i).addSlotBackground(SLOT);
            }
            addLastOutputSlot(builder, y, i).addSlotBackground(SLOT);
        }
        if (burner != null) {
            builder.addItemSlot(130, 81).bindSlot(burner);
        }
        if (cake != null) {
            builder.addItemSlot(149, 81).bindSlot(cake);
        }
    }

    private SlotBuilder addOutputSlot(SlotPlacementDefinition builder, int y, int i) {
        return builder.addItemSlot(i % 2 == 0 ? 128 : 147, y - 19 * (i / 2)).bindSlot(results.get(i));
    }

    private SlotBuilder addLastOutputSlot(SlotPlacementDefinition builder, int y, int i) {
        return builder.addItemSlot(i % 2 == 0 ? 138 : 147, y - 19 * (i / 2)).bindSlot(results.get(i));
    }

    @Override
    public void renderRecipe(RecipeScreenContext context) {
        GuiGraphicsExtractor graphics = context.guiGraphics();
        int size = results.size();
        AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 132, (size <= 4 ? 32 : 41) - (size - 1) / 2 * 19);
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        if (heat == HeatCondition.NONE) {
            AllGuiTextures.JEI_NO_HEAT_BAR.render(graphics, 0, 80);
            AllGuiTextures.JEI_SHADOW.render(graphics, 77, 68);
        } else {
            AllGuiTextures.JEI_HEAT_BAR.render(graphics, 0, 80);
            AllGuiTextures.JEI_LIGHT.render(graphics, 77, 88);
            graphics.guiRenderState.addPicturesInPictureState(new BasinBlazeBurnerRenderState(
                pose,
                87,
                69,
                heat.visualizeAsBlazeBurner()
            ));
        }
        graphics.guiRenderState.addPicturesInPictureState(new MixingBasinRenderState(pose, 87, -5));
        graphics.text(
            context.font(),
            CreateLang.translateDirect(heat.getTranslationKey()),
            5,
            86,
            heat.getColor(),
            false
        );
    }
}
