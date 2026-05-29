package com.example.dynamicguilib;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.File;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

@EventBusSubscriber(value = {Dist.CLIENT}, bus = EventBusSubscriber.Bus.GAME)
public class DynamicLibScripts {

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        // Команда: /gui_list
        event.getDispatcher().register(Commands.literal("gui_list")
            .executes(context -> {
                File folder = new File("config/dynamicgui/");
                File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));
                
                context.getSource().sendSystemMessage(Component.literal("--- Доступные интерфейсы ---").withStyle(ChatFormatting.GOLD));
                
                if (files != null && files.length > 0) {
                    for (File f : files) {
                        String name = f.getName().replace(".txt", "");
                        context.getSource().sendSystemMessage(Component.literal("- " + name).withStyle(ChatFormatting.GREEN));
                    }
                } else {
                    context.getSource().sendSystemMessage(Component.literal("Папка пуста!").withStyle(ChatFormatting.RED));
                }
                return 1;
            }));

        // Команда: /gui_open <name>
        event.getDispatcher().register(Commands.literal("gui_open")
            .then(Commands.argument("name", StringArgumentType.word())
                .suggests((context, builder) -> {
                    File folder = new File("config/dynamicgui/");
                    File[] files = folder.listFiles((dir, name) -> name.endsWith(".txt"));
                    if (files != null) {
                        for (File f : files) {
                            builder.suggest(f.getName().replace(".txt", ""));
                        }
                    }
                    return builder.buildFuture();
                })
                .executes(context -> {
                    String name = StringArgumentType.getString(context, "name");
                    UIManager.openUI(name);
                    return 1;
                })));
    }
}