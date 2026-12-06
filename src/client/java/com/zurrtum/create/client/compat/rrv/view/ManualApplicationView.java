package com.zurrtum.create.client.compat.rrv.view;

import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotBuilder;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.zurrtum.create.client.compat.rrv.CreateView;
import com.zurrtum.create.client.compat.rrv.category.ManualApplicationCategory;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.render.ManualBlockRenderState;
import com.zurrtum.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;

public class ManualApplicationView extends CreateView {
    private final Identifier id;
    private final List<SlotContent> results;
    private final FloatList chances;
    private final SlotContent target;
    private final SlotContent ingredient;
    private final boolean keepHeldItem;

    public ManualApplicationView(Identifier id, ManualApplicationRecipe recipe) {
        this.id = id;
        List<ProcessingOutput> results = recipe.results();
        int size = results.size();
        this.results = new ArrayList<>(size);
        chances = new FloatArrayList(size);
        for (int i = 0; i < size; i++) {
            ProcessingOutput result = results.get(i);
            this.results.add(SlotContent.of(result.create()));
            chances.add(result.chance());
        }
        target = SlotContent.of(recipe.target());
        ingredient = SlotContent.of(recipe.ingredient());
        keepHeldItem = recipe.keepHeldItem();
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public ReliableClientRecipeType getType() {
        return ManualApplicationCategory.INSTANCE;
    }

    @Override
    public List<SlotContent> getIngredients() {
        return List.of(ingredient, target);
    }

    @Override
    public List<SlotContent> getResults() {
        return results;
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        SlotBuilder slotBuilder = builder.addItemSlot(51, 1).bindSlot(ingredient).addSlotBackground(SLOT);
        if (keepHeldItem) {
            slotBuilder.addAdditionalStackModifier(NOT_CONSUMED);
        }
        builder.addItemSlot(27, 34).bindSlot(target).addSlotBackground(SLOT);
        int size = results.size();
        if (size == 1) {
            bindChanceSlot(builder.addItemSlot(132, 34).bindSlot(results.getFirst()), chances.getFloat(0));
        } else {
            for (int i = 0; i < size; i++) {
                bindChanceSlot(
                    builder.addItemSlot(i % 2 == 0 ? 128 : 147, 34 + i / 2 * -19).bindSlot(results.get(i)),
                    chances.getFloat(i)
                );
            }
        }
    }

    @Override
    public void renderRecipe(RecipeScreenContext context) {
        GuiGraphicsExtractor graphics = context.guiGraphics();
        AllGuiTextures.JEI_SHADOW.render(graphics, 67, 48);
        AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 79, 11);
        ItemStack stack = target.getByIndex(target.index());
        if (stack.getItem() instanceof BlockItem blockItem) {
            BlockState block = blockItem.getBlock().defaultBlockState();
            graphics.guiRenderState.addPicturesInPictureState(new ManualBlockRenderState(
                new Matrix3x2f(graphics.pose()),
                block,
                79,
                30
            ));
        }
    }
}
