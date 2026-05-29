package com.example.dynamicguilib;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ScriptProcessor {
    
    public static List<String> readLines(String pathStr) {
        try {
            // Читаем все строки из файла с кодировкой UTF-8
            return Files.readAllLines(Paths.get(pathStr), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("DEBUG: Ошибка при чтении файла: " + e.getMessage());
            // Если возникла ошибка (например, файл не найден), возвращаем пустой список
            return new ArrayList<>();
        } 
    }
}