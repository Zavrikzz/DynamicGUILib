package com.example.dynamicguilib;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

public class RenderUtils {

    public static void renderGraphicObject(GuiGraphics g, DynamicGUILib.GraphicObject obj) {
        if (obj.points.isEmpty()) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        
        Matrix4f matrix = g.pose().last().pose();
        float a = (obj.color >> 24 & 255) / 255.0F;
        float r = (obj.color >> 16 & 255) / 255.0F;
        float gr = (obj.color >> 8 & 255) / 255.0F;
        float b = (obj.color & 255) / 255.0F;

        Tesselator tesselator = Tesselator.getInstance();
        
        // Пересчитываем координаты на лету
        if (obj.flags.contains("filled")) {
            BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            for (var p : obj.points) {
                buffer.addVertex(matrix, DynamicGUILib.evalInt(p.xRaw()) + obj.offsetX, 
                                        DynamicGUILib.evalInt(p.yRaw()) + obj.offsetY, 0.0F).setColor(r, gr, b, a);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        } else {
            RenderSystem.lineWidth(obj.thickness);
            BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (var p : obj.points) {
                buffer.addVertex(matrix, DynamicGUILib.evalInt(p.xRaw()) + obj.offsetX, 
                                        DynamicGUILib.evalInt(p.yRaw()) + obj.offsetY, 0.0F).setColor(r, gr, b, a);
            }
            // Замыкаем контур для полигона
            var first = obj.points.get(0);
            buffer.addVertex(matrix, DynamicGUILib.evalInt(first.xRaw()) + obj.offsetX, 
                                    DynamicGUILib.evalInt(first.yRaw()) + obj.offsetY, 0.0F).setColor(r, gr, b, a);
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}