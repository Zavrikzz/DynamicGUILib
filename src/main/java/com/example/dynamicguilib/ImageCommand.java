package com.example.dynamicguilib;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public class ImageCommand implements UICommand {
    private final ResourceLocation texture;
    private final int x;
    private final int y;

    public ImageCommand(String path, int x, int y) {
        this.texture = ResourceLocation.parse(path);
        this.x = x;
        this.y = y;
    }

    @Override
    public void execute(GuiGraphics graphics) {
        // Отрисовка текстуры размером 16x16 пикселей
        graphics.blit(this.texture, this.x, this.y, 0.0F, 0.0F, 16, 16, 16, 16);
    }
}