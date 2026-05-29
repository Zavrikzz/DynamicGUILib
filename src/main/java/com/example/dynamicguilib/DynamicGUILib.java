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

    public static final Map<String, Function<String[], Consumer<GuiGraphics>>> ComponentRegistry = new HashMap<>();

    public static void register(String name, Function<String[], Consumer<GuiGraphics>> factory) {
        ComponentRegistry.put(name, factory);
    }

    public static void init() {
        ComponentRegistry.clear();

        // 1. Прямоугольник
        register("rect", (p) -> (g) -> {
            g.fill(evalInt(p[1]), evalInt(p[2]), evalInt(p[1]) + evalInt(p[3]), evalInt(p[2]) + evalInt(p[4]), evalColor(p[5]));
        });

        // 2. Треугольник
        register("tri", (p) -> (g) -> {
            fillTriangle(g, evalInt(p[1]), evalInt(p[2]), evalInt(p[3]), evalInt(p[4]), evalInt(p[5]), evalInt(p[6]), evalColor(p[7]));
        });

        // 3. Текст
        register("text", (p) -> (g) -> {
            g.drawString(Minecraft.getInstance().font, p[3].replace("_", " "), evalInt(p[1]), evalInt(p[2]), 0xFFFFFF);
        });

        // 4. Кастомная кнопка
        register("button_custom", (p) -> (g) -> {
            int x = evalInt(p[1]), y = evalInt(p[2]), w = evalInt(p[3]), h = evalInt(p[4]);
            g.fill(x, y, x + w, y + h, evalColor(p[5]));
            g.drawCenteredString(Minecraft.getInstance().font, p[6].replace("_", " "), x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
        });
    }

    private static void fillTriangle(GuiGraphics g, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        
        Matrix4f matrix = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        
        float a = (color >> 24 & 255) / 255.0F;
        float r = (color >> 16 & 255) / 255.0F;
        float gr = (color >> 8 & 255) / 255.0F;
        float b = (color & 255) / 255.0F;

        buffer.addVertex(matrix, (float)x1, (float)y1, 0.0F).setColor(r, gr, b, a);
        buffer.addVertex(matrix, (float)x2, (float)y2, 0.0F).setColor(r, gr, b, a);
        buffer.addVertex(matrix, (float)x3, (float)y3, 0.0F).setColor(r, gr, b, a);

        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    public static void runScript(List<String> lines, List<Consumer<GuiGraphics>> renderCommands, DynamicUIScreen screen) {
        init();
        Stack<Boolean> ifConditions = new Stack<>();
        ifConditions.push(true);
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.equals("}")) { if (ifConditions.size() > 1) ifConditions.pop(); continue; }
            
            boolean active = ifConditions.peek();
            if (line.startsWith("if ")) {
                if (!active) { ifConditions.push(false); } else {
                    String[] t = line.substring(3).replace("{", "").trim().split("\\s+");
                    int v1 = evalInt(t[0]), v2 = evalInt(t[2]);
                    boolean res = t[1].equals("==") ? (v1 == v2) : t[1].equals(">") ? (v1 > v2) : (v1 < v2);
                    ifConditions.push(res);
                } continue;
            }
            if (!active) continue;
            
            if (line.startsWith("var ")) {
                String[] p = line.substring(4).split("=");
                DynamicUIScreen.VARIABLES.put(p[0].trim(), evalMath(p[1].trim()));
                continue;
            }
            
            String[] t = line.split("\\s+");
            if (t[0].equals("button_vanilla")) screen.addVanillaButton(evalInt(t[1]), evalInt(t[2]), evalInt(t[3]), evalInt(t[4]), t[5].replace("_", " "), t[6]);
            else if (t[0].equals("checkbox_vanilla")) screen.addVanillaCheckbox(evalInt(t[1]), evalInt(t[2]), t[3].replace("_", " "), t[4]);
            else if (t[0].equals("dropdown_vanilla")) screen.addVanillaDropdown(evalInt(t[1]), evalInt(t[2]), evalInt(t[3]), evalInt(t[4]), t[5], t[6]);
            else if (ComponentRegistry.containsKey(t[0])) renderCommands.add(ComponentRegistry.get(t[0]).apply(t));
        }
    }

    public static void handleAction(String action) {
        // Если есть '=', меняем переменную
        if (action.contains("=")) {
            String[] p = action.split("=");
            DynamicUIScreen.VARIABLES.put(p[0].trim(), evalMath(p[1].trim()));
        } else {
            // Иначе это имя действия из ActionRegistry
            ActionRegistry.execute(action, new HashMap<>());
        }
        
        // Обновляем экран
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DynamicUIScreen s) {
            s.init(mc, s.width, s.height);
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

    public static int evalMath(String e) {
        e = e.replaceAll("\\s+", "").replace("{", "").replace("}", "");
        String o = e.contains("+") ? "+" : e.contains("-") ? "-" : e.contains("*") ? "*" : e.contains("/") ? "/" : "";
        if (o.isEmpty()) return evalInt(e);
        String[] p = e.split("\\" + o);
        int l = evalInt(p[0]), r = evalInt(p[1]);
        return o.equals("+") ? l + r : o.equals("-") ? l - r : o.equals("*") ? l * r : (r != 0 ? l / r : 0);
    }
}