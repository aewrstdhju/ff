package ru.lesforest.world;

import java.util.UUID;

import com.mojang.brigadier.Command;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import ru.lesforest.block.ModBlocks;

public final class ForestCommands {
	private ForestCommands() {
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				Commands.literal("lesforest")
						.then(Commands.literal("status").executes(context -> {
							var player = context.getSource().getPlayerOrException();
							var level = context.getSource().getServer().overworld();
							CampActions.status(level, ForestState.get(level.getServer()), player);
							return Command.SINGLE_SUCCESS;
						}))
						// Для тестов: сразу наступает следующее утро.
						.then(Commands.literal("day")
								.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
								.executes(context -> {
									var level = context.getSource().getServer().overworld();
									ForestState s = ForestState.get(level.getServer());

									if (s.active) {
										ForestManager.newDay(level, s);
									}

									return Command.SINGLE_SUCCESS;
								}))
						.then(Commands.literal("reset")
								.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
								.executes(context -> {
									var level = context.getSource().getServer().overworld();
									ForestState s = ForestState.get(level.getServer());
									if (s.active && level.getBlockState(s.heart).is(ModBlocks.FOREST_HEART)) {
										level.setBlockAndUpdate(s.heart, Blocks.AIR.defaultBlockState());
									}

									if (!s.bossId.isEmpty()) {
										var rootman = level.getEntity(UUID.fromString(s.bossId));

										if (rootman != null) {
											rootman.discard();
										}
									}

									s.active = false;
									s.won = false;
									s.cycle = 0;
									s.bossId = "";
									s.setDirty();
									context.getSource().sendSuccess(() -> Component.translatable("message.lesforest.reset"), true);
									return Command.SINGLE_SUCCESS;
								}))));
	}
}
