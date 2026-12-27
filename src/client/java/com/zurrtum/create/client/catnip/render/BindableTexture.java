package com.zurrtum.create.client.catnip.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public interface BindableTexture {
    default TextureSetup bind() {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        TextureHandle texture = manager.getTexture(getLocation());
        return TextureSetup.singleTexture(texture.textureView(), texture.sampler());
    }

    Identifier getLocation();
}
