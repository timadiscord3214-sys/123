package ru.reppetukhi;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class RepPetukhi implements ModInitializer {
    public static final String MOD_ID = "rep_petukhi";

    public static final Item FANTASY_CARGO = Registry.register(
            Registries.ITEM, id("fantasy_cargo"),
            new Item(new Item.Settings().maxCount(16))
    );

    public static final Block STREET_WORKBENCH = Registry.register(
            Registries.BLOCK, id("street_workbench"),
            new Block(AbstractBlock.Settings.copy(Blocks.CRAFTING_TABLE)
                    .mapColor(MapColor.DARK_GRAY).strength(2.0f))
    );

    public static final Item STREET_WORKBENCH_ITEM = Registry.register(
            Registries.ITEM, id("street_workbench"),
            new BlockItem(STREET_WORKBENCH, new Item.Settings())
    );

    @Override
    public void onInitialize() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            RepPlayerData data = RepPlayerData.get(server);
            if (data.createIfMissing(handler.player.getUuid())) {
                data.markDirty();
                handler.player.sendMessage(Text.literal("Добро пожаловать в «Реп петухи»! Твой стартовый капитал: $100."), false);
            }
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> RepPlayerData.get(server));
        registerCommands();
    }

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("rep")
                .then(CommandManager.literal("balance").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    RepPlayerData data = RepPlayerData.get(ctx.getSource().getServer());
                    int balance = data.getMoney(player.getUuid());
                    ctx.getSource().sendFeedback(() -> Text.literal("Баланс: $" + balance), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("profile").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    RepPlayerData data = RepPlayerData.get(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal(
                            "Уровень: " + data.getLevel(player.getUuid()) +
                            " | Деньги: $" + data.getMoney(player.getUuid())
                    ), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(CommandManager.literal("work").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    RepPlayerData data = RepPlayerData.get(ctx.getSource().getServer());
                    data.addMoney(player.getUuid(), 10);
                    data.markDirty();
                    ctx.getSource().sendFeedback(() -> Text.literal("Игровое поручение выполнено: +$10."), false);
                    return Command.SINGLE_SUCCESS;
                }))
            )
        );
    }
}
