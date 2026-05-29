package com.example.dynamicguilib;

import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public class ButtonCommand implements UICommand {
    private final boolean enabled;
    private final int x, y, width, height;
    private final String label;
    private final String action;
    private final Map<String, String> data;

    public ButtonCommand(boolean enabled, int x, int y, int width, int height, String label, String action, Map<String, String> data) {
        this.enabled = enabled;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.label = label;
        this.action = action;
        this.data = data;
    }

    @Override
    public void execute(GuiGraphics g) {
        // Здесь можно добавить логику кастомной отрисовки кнопки,
        // если ты не используешь стандартные виджеты Minecraft.
        // Например: g.fill(x, y, x + width, y + height, 0xFFFFFFFF);
    }
}