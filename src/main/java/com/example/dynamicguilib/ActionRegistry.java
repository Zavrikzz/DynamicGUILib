package com.example.dynamicguilib;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class ActionRegistry {
    // Хранилище действий: ID действия -> логика выполнения
    private static final Map<String, Consumer<Map<String, String>>> ACTIONS = new HashMap<>();

    // Метод для регистрации нового действия
    public static void register(String id, Consumer<Map<String, String>> action) {
        ACTIONS.put(id, action);
    }

    // Метод для вызова действия
    public static void execute(String id, Map<String, String> args) {
        if (ACTIONS.containsKey(id)) {
            ACTIONS.get(id).accept(args);
        }
    }
}