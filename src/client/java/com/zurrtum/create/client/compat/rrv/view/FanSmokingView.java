package com.zurrtum.create.client.compat.rrv.view;

import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.zurrtum.create.client.compat.rrv.CreateView;
import com.zurrtum.create.client.compat.rrv.category.FanSmokingCategory;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.render.FanRenderState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2f;

import java.util.List;

public class FanSmokingView extends CreateView {
    private final Identifier id;
    private final SlotContent result;
    private final SlotContent ingredient;

    public FanSmokingView(Identifier id, SmokingRecipe recipe) {
        this.id = id;
        result = SlotContent.of(recipe.result());
        ingredient = SlotContent.of(recipe.input());
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public ReliableClientRecipeType getType() {
        return FanSmokingCategory.INSTANCE;
    }

    @Override
    public List<SlotContent> getIngredients() {
        return List.of(ingredient);
    }

    @Override
    public List<SlotContent> getResults() {
        return List.of(result);
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        builder.addItemSlot(17, 55).bindSlot(ingredient).addSlotBackground(SLOT);
        builder.addItemSlot(137, 55).bindSlot(result).addSlotBackground(SLOT);
    }

    @Override
    public void renderRecipe(RecipeScreenContext context) {
        GuiGraphicsExtractor graphics = context.guiGraphics();
        AllGuiTextures.JEI_SHADOW.render(graphics, 42, 34);
        AllGuiTextures.JEI_LIGHT.render(graphics, 61, 46);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 50, 58);
        graphics.guiRenderState.addPicturesInPictureState(new FanRenderState(
            new Matrix3x2f(graphics.pose()),
            52,
            11,
            Blocks.FIRE.defaultBlockState()
        ));
    }
}
