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
    public static List<List<String>> loopBlocks = new ArrayList<>();
    private static final Random RANDOM = new Random();

    public static void register(String name, Function<String[], Consumer<GuiGraphics>> factory) {
        ComponentRegistry.put(name, factory);
    }

    public static void init() {
        ComponentRegistry.clear();
        loopBlocks.clear();

        // Базовые компоненты
        register("rect", (p) -> (g) -> {
            g.fill(evalInt(p[1]), evalInt(p[2]), evalInt(p[1]) + evalInt(p[3]), evalInt(p[2]) + evalInt(p[4]), evalColor(p[5]));
        });

        register("tri", (p) -> (g) -> {
            fillTriangle(g, evalInt(p[1]), evalInt(p[2]), evalInt(p[3]), evalInt(p[4]), evalInt(p[5]), evalInt(p[6]), evalColor(p[7]));
        });

        register("text", (p) -> (g) -> {
            g.drawString(Minecraft.getInstance().font, evalText(p[3]), evalInt(p[1]), evalInt(p[2]), 0xFFFFFF);
        });

        register("button_custom", (p) -> (g) -> {
            int x = evalInt(p[1]), y = evalInt(p[2]), w = evalInt(p[3]), h = evalInt(p[4]);
            g.fill(x, y, x + w, y + h, evalColor(p[5]));
            g.drawCenteredString(Minecraft.getInstance().font, evalText(p[6]), x + w / 2, y + (h - 8) / 2, 0xFFFFFF);
        });

        // НОВЫЕ КОМПОНЕНТЫ ЗАРЕГИСТРИРОВАНЫ ЗДЕСЬ
        register("sound", (p) -> (g) -> {
            Minecraft.getInstance().player.playSound(
                net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        });

        register("input_field", (p) -> (g) -> {
            // Внимание: метод addInput должен быть в DynamicUIScreen
        });
    }

    public static void executeBlock(List<String> block) {
        Stack<Boolean> ifConditions = new Stack<>();
        Stack<Boolean> wasIfTrue = new Stack<>();
        ifConditions.push(true);
        wasIfTrue.push(true);

        for (String line : block) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            if (line.startsWith("wait ")) {
                int ticks = evalInt(line.substring(5));
                int currentWait = evalInt("{wait_timer}");
                if (currentWait < ticks) {
                    DynamicUIScreen.VARIABLES.put("wait_timer", currentWait + 1);
                    return;
                }
                DynamicUIScreen.VARIABLES.put("wait_timer", 0);
                continue;
            }

            if (line.startsWith("if ")) {
                String[] t = line.substring(3).replace("{", "").replace("}", "").trim().split("\\s+");
                int v1 = evalInt(t[0]), v2 = evalInt(t[2]);
                boolean res = t[1].equals("==") ? (v1 == v2) : t[1].equals(">") ? (v1 > v2) : (v1 < v2);
                ifConditions.push(res);
                wasIfTrue.push(res);
                continue;
            }
            
            if (line.startsWith("else")) {
                boolean previous = wasIfTrue.pop();
                ifConditions.pop();
                ifConditions.push(!previous);
                continue;
            }

            if (line.equals("}")) { 
                if (ifConditions.size() > 1) { ifConditions.pop(); wasIfTrue.pop(); }
                continue; 
            }

            if (!ifConditions.peek()) continue;
            handleAction(line);
        }
    }

    public static void runLoopCommands(DynamicUIScreen screen) {
        for (List<String> block : loopBlocks) {
            executeBlock(block);
        }
    }

    public static void runScript(List<String> lines, List<Consumer<GuiGraphics>> renderCommands, DynamicUIScreen screen) {
        init(); // Инициализируем компоненты один раз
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
            
            // Обработка ванильных элементов
            if (t[0].equals("button_vanilla")) { screen.addVanillaButton(evalInt(t[1]), evalInt(t[2]), evalInt(t[3]), evalInt(t[4]), t[5].replace("_", " "), t[6]); continue; }
            if (t[0].equals("checkbox_vanilla")) { screen.addVanillaCheckbox(evalInt(t[1]), evalInt(t[2]), t[3].replace("_", " "), t[4]); continue; }
            if (t[0].equals("dropdown_vanilla")) { screen.addVanillaDropdown(evalInt(t[1]), evalInt(t[2]), evalInt(t[3]), evalInt(t[4]), t[5], t[6]); continue; }
            
            // Если это компонент, добавляем в рендер
            if (ComponentRegistry.containsKey(t[0])) { 
                renderCommands.add(ComponentRegistry.get(t[0]).apply(t)); 
            } else { 
                handleAction(line); 
            }
        }
    }

    public static void handleAction(String action) {
    if (action.contains("=")) {
        String[] p = action.split("=");
        String key = p[0].trim();
        String value = p[1].trim();

        // Проверяем, массив ли это (есть ли "[" и "]")
        if (value.startsWith("[") && value.endsWith("]")) {
            // Убираем скобки и делим по запятой
            String content = value.substring(1, value.length() - 1);
            String[] items = content.split(",");
            List<Integer> list = new ArrayList<>();
            for (String item : items) {
                list.add(Integer.parseInt(item.trim()));
            }
            DynamicUIScreen.VARIABLES.put(key, list);
        } else {
            // Обычная переменная
            DynamicUIScreen.VARIABLES.put(key, evalMath(value));
        }
        
        // Обновляем экран, если изменились данные
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DynamicUIScreen s) s.init();
    }
}

    // --- Утилиты ---
    public static String evalText(String text) {
        String res = text.replace("_", " ");
        for (String key : DynamicUIScreen.VARIABLES.keySet()) {
            res = res.replace("{" + key + "}", String.valueOf(DynamicUIScreen.VARIABLES.get(key)));
        }
        return res;
    }

    public static int evalInt(String t) {
        t = t.replace("{", "").replace("}", "").trim();
        if (t.startsWith("random ")) {
            String[] parts = t.split("\\s+");
            if (parts.length >= 3) {
                try {
                    int min = Integer.parseInt(parts[1]);
                    int max = Integer.parseInt(parts[2]);
                    return RANDOM.nextInt(max - min + 1) + min;
                } catch (Exception e) { return 0; }
            }
        }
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