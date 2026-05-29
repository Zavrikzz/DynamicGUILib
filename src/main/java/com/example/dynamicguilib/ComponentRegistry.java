package com.example.dynamicguilib;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class ComponentRegistry {
    private static final Map<String, ComponentFactory> REGISTRY = new HashMap<>();
    private static boolean isInitialized = false;

    // Регистрация новой команды
    public static void register(String name, ComponentFactory factory) {
        REGISTRY.put(name, factory);
    }

    // Создание команды по типу и списку параметров
    public static UICommand create(String type, String[] parts) {
        if (!isInitialized) {
            DynamicGUILib.init();
            isInitialized = true;
        }

        ComponentFactory factory = REGISTRY.get(type);

        if (factory == null) {
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.sendSystemMessage(
                    Component.literal("§c[DynamicGUI Error] Неизвестная команда: " + type));
            }
            return null;
        }

        return factory.create(parts);
    }

    // Интерфейс фабрики для создания команд
    public interface ComponentFactory {
        UICommand create(String[] args);
    }
}