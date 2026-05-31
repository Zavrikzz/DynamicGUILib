package com.example.dynamicguilib;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DynamicUIScreen extends Screen {
    public static final Map<String, Object> VARIABLES = new HashMap<>();
    private final List<Consumer<GuiGraphics>> renderCommands = new ArrayList<>();
    private final List<String> scriptLines;

    public DynamicUIScreen(List<String> lines) {
        super(Component.literal("DynamicGUI"));
        this.scriptLines = lines;
    }

    @Override
    protected void init() {
        super.init();
        clearWidgets();
        this.renderCommands.clear();
        // Очищаем объекты перед инициализацией скрипта
        DynamicGUILib.GRAPHIC_OBJECTS.clear();
        DynamicGUILib.runScript(this.scriptLines, this.renderCommands, this);
    }

    public void addVanillaButton(int x, int y, int w, int h, String text, String action) {
        addRenderableWidget(Button.builder(Component.literal(text), btn -> DynamicGUILib.handleAction(action))
                .bounds(x, y, w, h).build());
    }

    public void addVanillaCheckbox(int x, int y, String text, String varName) {
        Object val = VARIABLES.get(varName);
        boolean active = (val instanceof Boolean) && (Boolean) val; 
        
        Checkbox box = Checkbox.builder(Component.literal(text), this.font)
                .pos(x, y)
                .selected(active)
                .onValueChange((cb, checked) -> {
                    VARIABLES.put(varName, checked);
                }).build();
        addRenderableWidget(box);
    }

    public void addVanillaDropdown(int x, int y, int w, int h, String optionsRaw, String varName) {
        List<String> options = Arrays.asList(optionsRaw.split(","));
        String current = VARIABLES.containsKey(varName) ? String.valueOf(VARIABLES.get(varName)) : options.get(0);

        CycleButton<String> cycleButton = CycleButton.builder(Component::literal)
                .withValues(options)
                .withInitialValue(options.contains(current) ? current : options.get(0))
                .create(x, y, w, h, Component.literal("Выбор:"), (btn, newValue) -> VARIABLES.put(varName, newValue));

        addRenderableWidget(cycleButton);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float f) {
        renderBackground(g, mouseX, mouseY, f);
        
        // 1. Логика цикла (обновление переменных)
        DynamicGUILib.runLoopCommands(this);
        
        // 2. Обновление координат графических объектов
        DynamicGUILib.updateGraphicObjects();
        
        // 3. Рисуем обычные компоненты
        for (Consumer<GuiGraphics> cmd : this.renderCommands) {
            cmd.accept(g);
        }
        
        // 4. Рисуем сложные графические объекты
        for (Object obj : DynamicGUILib.GRAPHIC_OBJECTS.values()) {
            if (obj instanceof DynamicGUILib.GraphicObject gObj) {
                RenderUtils.renderGraphicObject(g, gObj);
            }
        }
        
        // 5. Рисуем кнопки и виджеты
        super.render(g, mouseX, mouseY, f);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float f) {
        g.fillGradient(0, 0, this.width, this.height, -1072689136, -804253680);
    }

    @Override
    public void removed() {
        super.removed();
        // Чистим память при закрытии экрана
        DynamicGUILib.GRAPHIC_OBJECTS.clear();
        VARIABLES.clear();
        DynamicGUILib.loopBlocks.clear();
    }
}