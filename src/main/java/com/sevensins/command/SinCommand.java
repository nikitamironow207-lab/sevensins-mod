package com.sevensins.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sevensins.sin.SinArtifactHelper;
import com.sevensins.sin.SinType;
import net.minecraft.command.CommandSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Arrays;

public class SinCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("sevensins")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("give")
                        .then(CommandManager.argument("sin", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                        Arrays.stream(SinType.values()).map(SinType::asString), builder))
                                .then(CommandManager.argument("state", StringArgumentType.word())
                                        .suggests((ctx, builder) -> CommandSource.suggestMatching(
                                                new String[]{"sleeping", "awakened"}, builder))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                            SinType sin = SinType.fromId(StringArgumentType.getString(ctx, "sin"));
                                            String state = StringArgumentType.getString(ctx, "state");
                                            if (sin == null) {
                                                ctx.getSource().sendError(Text.literal("Неизвестный грех!"));
                                                return 0;
                                            }
                                            ItemStack stack = state.equalsIgnoreCase("awakened")
                                                    ? SinArtifactHelper.createAwakenedArtifact(sin, player)
                                                    : SinArtifactHelper.createSleepingArtifact(sin);
                                            player.getInventory().offerOrDrop(stack);
                                            ctx.getSource().sendFeedback(() -> Text.literal("Выдан артефакт: " + sin.asString()), false);
                                            return 1;
                                        })))));
    }
}