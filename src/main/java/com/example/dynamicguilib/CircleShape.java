package com.example.dynamicguilib;

import net.minecraft.client.gui.GuiGraphics;

public class CircleShape implements Shape {
    @Override
    public void draw(GuiGraphics graphics, String[] args) {
        // args[1] = x, args[2] = y, args[3] = radius, args[4] = color
        try {
            int x = Integer.parseInt(args[1]);
            int y = Integer.parseInt(args[2]);
            int r = Integer.parseInt(args[3]);
            int color = (int) Long.parseLong(args[4].replace("0x", ""), 16);

            // Простой алгоритм отрисовки заполненного круга (уравнение окружности)
            for (int i = -r; i <= r; i++) {
                for (int j = -r; j <= r; j++) {
                    if (i * i + j * j <= r * r) {
                        graphics.fill(x + i, y + j, x + i + 1, y + j + 1, color);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Ошибка отрисовки круга: " + e.getMessage());
        }
    }
}