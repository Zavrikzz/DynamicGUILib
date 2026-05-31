package com.example.dynamicguilib;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

public class DynamicGUILib {
    public static final Map<String, Object> GRAPHIC_OBJECTS = new HashMap<>();
    public static final Map<String, Function<String[], Consumer<GuiGraphics>>> ComponentRegistry = new HashMap<>();
    public static List<List<String>> loopBlocks = new ArrayList<>();
    private static final Random RANDOM = new Random();

    public static record Point(String xRaw, String yRaw) {}

   public static class GraphicObject {
    public String name;
    public List<Point> points = new ArrayList<>();
    
    // ЭТО ДЛЯ НАСЛЕДОВАНИЯ (объект в объекте)
    public List<GraphicObject> children = new ArrayList<>();
    
    public int color = 0xFFFFFFFF;
    public int thickness = 1;
    public int offsetX = 0;
    public int offsetY = 0;
    public String onClickFunction; // Для интерактивности

    // РЕКУРСИВНЫЙ МЕТОД ОТРИСОВКИ
    // parentX и parentY — это координаты родителя, к которым мы прибавляем свои
    public void render(GuiGraphics g, int parentX, int parentY) {
        int currentX = parentX + offsetX;
        int currentY = parentY + offsetY;

        // 1. Рисуем сам объект (через RenderUtils или прямо здесь)
        drawMe(g, currentX, currentY);

        // 2. РЕКУРСИЯ: Рисуем всех детей, передавая им свои координаты как "родительские"
        for (GraphicObject child : children) {
            child.render(g, currentX, currentY);
        }
    }

    private void drawMe(GuiGraphics g, int x, int y) {
        // Твоя логика отрисовки (rect, poly, image и т.д.)
    }
}
    public static void init() {
        ComponentRegistry.clear();
        loopBlocks.clear();
        register("rect", (p) -> (g) -> g.fill(evalInt(p[1]), evalInt(p[2]), evalInt(p[1]) + evalInt(p[3]), evalInt(p[2]) + evalInt(p[4]), evalColor(p[5])));
        register("tri", (p) -> (g) -> fillTriangle(g, evalInt(p[1]), evalInt(p[2]), evalInt(p[3]), evalInt(p[4]), evalInt(p[5]), evalInt(p[6]), evalColor(p[7])));
        register("text", (p) -> (g) -> g.drawString(Minecraft.getInstance().font, evalText(p[3]), evalInt(p[1]), evalInt(p[2]), 0xFFFFFF));
    }

    public static void register(String name, Function<String[], Consumer<GuiGraphics>> factory) {
        ComponentRegistry.put(name, factory);
    }

    public static void updateGraphicObjects() {
        for (Object obj : GRAPHIC_OBJECTS.values()) {
            if (obj instanceof GraphicObject gObj) {
                gObj.offsetX = evalInt(gObj.offsetRawX);
                gObj.offsetY = evalInt(gObj.offsetRawY);
            }
        }
    }

    public static void runScript(List<String> lines, List<Consumer<GuiGraphics>> renderCommands, DynamicUIScreen screen) {
        init();
        boolean inLoop = false;
        List<String> currentLoopBlock = new ArrayList<>();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.equals("loop {")) { inLoop = true; continue; }
            if (line.equals("}")) { 
                if (inLoop) { loopBlocks.add(new ArrayList<>(currentLoopBlock)); currentLoopBlock.clear(); inLoop = false; }
                continue; 
            }
            if (inLoop) { currentLoopBlock.add(line); continue; }
            String[] t = line.split("\\s+");
            if (t[0].equals("button_vanilla")) { screen.addVanillaButton(evalInt(t[1]), evalInt(t[2]), evalInt(t[3]), evalInt(t[4]), t[5].replace("_", " "), t[6]); }
            else if (ComponentRegistry.containsKey(t[0])) { renderCommands.add(ComponentRegistry.get(t[0]).apply(t)); }
            else { handleAction(line); }
        }
    }

    public static void runLoopCommands(DynamicUIScreen screen) {
        for (List<String> block : loopBlocks) { executeBlock(block); }
    }

    public static void executeBlock(List<String> block) {
        for (String line : block) { handleAction(line); }
    }

    public static void handleAction(String action) {
        if (!action.contains("=")) return;
        String[] p = action.split("=", 2);
        String key = p[0].trim();
        String value = p[1].trim();
        if (value.startsWith("[") && value.endsWith("]")) {
            String content = value.substring(1, value.length() - 1);
            String[] items = content.split(",");
            GraphicObject obj = new GraphicObject();
            for (String item : items) {
                item = item.trim();
                if (item.equals("poly")) { obj.flags.add("poly"); }
                else if (item.equals("filled")) { obj.flags.add("filled"); }
                else if (item.startsWith("offset:")) { String[] pos = item.split(":"); obj.offsetRawX = pos[1]; obj.offsetRawY = pos[2]; }
                else if (item.startsWith("color:")) { obj.color = evalColor(item.split(":")[1]); }
                else if (item.startsWith("thick:")) { obj.thickness = evalInt(item.split(":")[1]); }
                else if (item.contains(":")) { String[] coords = item.split(":"); obj.points.add(new Point(coords[0], coords[1])); }
            }
            GRAPHIC_OBJECTS.put(key, obj);
        } else {
            DynamicUIScreen.VARIABLES.put(key, evalMath(value));
        }
    }

    public static int evalInt(String t) {
        t = t.replace("{", "").replace("}", "").trim();
        if (DynamicUIScreen.VARIABLES.containsKey(t)) return ((Number)DynamicUIScreen.VARIABLES.get(t)).intValue();
        try { return Integer.parseInt(t); } catch (Exception e) { return 0; }
    }

    public static int evalColor(String t) {
        try { return t.startsWith("0x") ? (int) Long.parseLong(t.replace("0x", ""), 16) : Integer.parseInt(t); } catch (Exception e) { return 0xFFFFFFFF; }
    }

    public static String evalText(String t) { return t.replace("_", " "); }
    public static int evalMath(String e) { return evalInt(e); }

    private static void fillTriangle(GuiGraphics g, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f matrix = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float a = (color >> 24 & 255) / 255.0F, r = (color >> 16 & 255) / 255.0F, gr = (color >> 8 & 255) / 255.0F, b = (color & 255) / 255.0F;
        buffer.addVertex(matrix, (float)x1, (float)y1, 0.0F).setColor(r, gr, b, a);
        buffer.addVertex(matrix, (float)x2, (float)y2, 0.0F).setColor(r, gr, b, a);
        buffer.addVertex(matrix, (float)x3, (float)y3, 0.0F).setColor(r, gr, b, a);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}