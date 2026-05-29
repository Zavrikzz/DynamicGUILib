package com.example.dynamicguilib;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class UIManager {
    
    public static void openUI(String fileName) {
        File configDir = new File("config/dynamicgui/");
        File configFile = new File(configDir, fileName + ".txt");

        // Если файл не существует, создаем шаблон
        if (!configFile.exists()) {
            try {
                configDir.mkdirs();
                configFile.createNewFile();
                
                FileWriter writer = new FileWriter(configFile);
                writer.write("# Базовый шаблон интерфейса\n");
                writer.write("fill 10 10 150 150 0x88000000\n");
                writer.write("text 20 20 Тест_Интерфейса\n");
                writer.close();
                
                if (Minecraft.getInstance().player != null) {
                    Minecraft.getInstance().player.sendSystemMessage(
                        Component.literal("§a[DynamicGUI] Создан новый шаблон: " + configFile.getAbsolutePath()));
                }
            } catch (IOException e) {
                System.err.println("Ошибка при создании файла: " + e.getMessage());
                return;
            } 
        }
        
        // Читаем линии из файла с помощью твоего процессора
        List<String> lines = ScriptProcessor.readLines(configFile.getAbsolutePath());

        // Открываем экран в главном потоке Minecraft
        Minecraft.getInstance().execute(() -> 
            Minecraft.getInstance().setScreen(new DynamicUIScreen(lines))
        );
    }
}