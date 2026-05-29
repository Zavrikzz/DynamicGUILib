package com.example.dynamicguilib;

public class MiniLanguageParser {
    
    public static UICommand parse(String line) {
        line = line.trim();
        
        // Игнорируем пустые строки и комментарии
        if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) {
            return null;
        }
        
        // Разделяем строку по пробелам
        String[] parts = line.split("\\s+");
        
        // Просим реестр создать команду на основе первого слова
        UICommand cmd = ComponentRegistry.create(parts[0], parts);
        
        if (cmd == null) {
            System.err.println("DEBUG: Неизвестная команда: " + parts[0]);
        }
        
        return cmd;
    }
}