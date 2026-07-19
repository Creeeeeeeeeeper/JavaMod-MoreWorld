package com.moreworld.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import com.moreworld.MoreWorldMod;
import com.moreworld.WorldConfig;
import com.moreworld.WorldConfigStorage;
import com.moreworld.WorldManager;
import com.moreworld.PlayerPositionStorage;
import com.moreworld.TpCountStorage;
import com.moreworld.WorldSpawnStorage;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

public class MultiWorldCommands {
    private static boolean isOp(CommandSourceStack source) {
        return source.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS));
    }

    private static CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestWorlds(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        MinecraftServer server = ctx.getSource().getServer();
        builder.suggest("overworld");
        builder.suggest("the_nether");
        builder.suggest("the_end");
        for (ResourceKey<Level> key : server.levelKeys()) {
            if (key.identifier().getNamespace().equals("minecraft") && !key.equals(Level.OVERWORLD) && !key.equals(Level.NETHER) && !key.equals(Level.END)) {
                builder.suggest(key.identifier().getPath());
            }
        }
        for (WorldConfig config : WorldManager.getStorage(ctx.getSource().getServer()).getWorlds()) {
            builder.suggest(config.name());
        }
        return builder.buildFuture();
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("moreworld")
            .then(Commands.literal("create")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("name", StringArgumentType.string())
                    .executes(ctx -> executeCreate(ctx, StringArgumentType.getString(ctx, "name"), ThreadLocalRandom.current().nextLong(), "normal"))
                    .then(Commands.argument("seed", LongArgumentType.longArg())
                        .executes(ctx -> executeCreate(ctx, StringArgumentType.getString(ctx, "name"), LongArgumentType.getLong(ctx, "seed"), "normal"))
                        .then(Commands.argument("generator", StringArgumentType.word())
                            .suggests((ctx, builder) -> { builder.suggest("normal"); builder.suggest("flat"); builder.suggest("nether"); builder.suggest("end"); return builder.buildFuture(); })
                            .executes(ctx -> executeCreate(ctx, StringArgumentType.getString(ctx, "name"), LongArgumentType.getLong(ctx, "seed"), StringArgumentType.getString(ctx, "generator")))
                        )
                    )
                    .then(Commands.literal("generator")
                        .then(Commands.argument("gen", StringArgumentType.word())
                            .suggests((ctx, builder) -> { builder.suggest("normal"); builder.suggest("flat"); builder.suggest("nether"); builder.suggest("end"); return builder.buildFuture(); })
                            .executes(ctx -> executeCreate(ctx, StringArgumentType.getString(ctx, "name"), ThreadLocalRandom.current().nextLong(), StringArgumentType.getString(ctx, "gen")))
                        )
                    )
                )
            )
            .then(Commands.literal("delete")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("name", StringArgumentType.string())
                    .suggests((ctx, builder) -> { for (WorldConfig c : WorldManager.getStorage(ctx.getSource().getServer()).getWorlds()) builder.suggest(c.name()); return builder.buildFuture(); })
                    .executes(ctx -> executeDelete(ctx, StringArgumentType.getString(ctx, "name"), false))
                    .then(Commands.literal("confirm")
                        .executes(ctx -> executeDelete(ctx, StringArgumentType.getString(ctx, "name"), true))
                    )
                )
            )
            .then(Commands.literal("tp")
                .then(Commands.argument("player", EntityArgument.players())
                    .then(Commands.argument("world", StringArgumentType.word())
                        .suggests(MultiWorldCommands::suggestWorlds)
                        .executes(ctx -> executeTeleport(ctx, StringArgumentType.getString(ctx, "world"), EntityArgument.getPlayers(ctx, "player"), null, false))
                        .then(Commands.literal("withspawn")
                            .executes(ctx -> executeTeleport(ctx, StringArgumentType.getString(ctx, "world"), EntityArgument.getPlayers(ctx, "player"), null, true))
                        )
                        .then(Commands.argument("pos", Vec3Argument.vec3())
                            .executes(ctx -> executeTeleport(ctx, StringArgumentType.getString(ctx, "world"), EntityArgument.getPlayers(ctx, "player"), Vec3Argument.getVec3(ctx, "pos"), false))
                        )
                    )
                )
            )
            .then(Commands.literal("setspawn")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("world", StringArgumentType.word())
                    .suggests(MultiWorldCommands::suggestWorlds)
                    .then(Commands.argument("pos", Vec3Argument.vec3())
                        .executes(ctx -> executeSetSpawn(ctx, StringArgumentType.getString(ctx, "world"), Vec3Argument.getVec3(ctx, "pos")))
                    )
                )
            )
            .then(Commands.literal("rmspawn")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("world", StringArgumentType.word())
                    .suggests(MultiWorldCommands::suggestWorlds)
                    .executes(ctx -> executeRmSpawn(ctx, StringArgumentType.getString(ctx, "world")))
                )
            )
            .then(Commands.literal("list")
                .executes(ctx -> executeList(ctx))
            )
            .then(Commands.literal("info")
                .then(Commands.argument("name", StringArgumentType.string())
                    .suggests((ctx, builder) -> { for (WorldConfig c : WorldManager.getStorage(ctx.getSource().getServer()).getWorlds()) builder.suggest(c.name()); return builder.buildFuture(); })
                    .executes(ctx -> executeInfo(ctx, StringArgumentType.getString(ctx, "name")))
                )
            )
            .then(Commands.literal("reload")
                .requires(MultiWorldCommands::isOp)
                .executes(ctx -> executeReload(ctx))
            )
            .then(Commands.literal("grant")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("count", LongArgumentType.longArg(1))
                        .executes(ctx -> executeGrant(ctx, EntityArgument.getPlayer(ctx, "player"), LongArgumentType.getLong(ctx, "count")))
                    )
                )
            )
            .then(Commands.literal("deprive")
                .requires(MultiWorldCommands::isOp)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> executeDeprive(ctx, EntityArgument.getPlayer(ctx, "player"), -1))
                    .then(Commands.argument("count", LongArgumentType.longArg(1))
                        .executes(ctx -> executeDeprive(ctx, EntityArgument.getPlayer(ctx, "player"), LongArgumentType.getLong(ctx, "count")))
                    )
                )
            )
        );
    }

    private static int executeCreate(CommandContext<CommandSourceStack> ctx, String name, long seed, String generator) {
        if (!isOp(ctx.getSource())) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.grant.no_permission"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        WorldConfigStorage storage = WorldManager.getStorage(server);

        if (storage.hasWorld(name)) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.create.exists", name));
            return 0;
        }

        if (!Set.of("normal", "flat", "nether", "end").contains(generator)) {
            ctx.getSource().sendFailure(Component.literal("Invalid generator: " + generator + ". Use normal, flat, nether, or end."));
            return 0;
        }

        try {
            WorldConfig config = new WorldConfig(name, seed, generator);
            storage.addWorld(config);
            WorldManager.createWorld(server, config);
            ctx.getSource().sendSuccess(
                () -> Component.translatable("moreworld.command.create.success", name, String.valueOf(seed), generator),
                true
            );
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendFailure(Component.literal("Failed to create world: " + e.getMessage()));
            return 0;
        }
    }

    private static final Set<String> VANILLA_DIMENSIONS = Set.of("overworld", "the_nether", "the_end");

    private static boolean isVanillaDimension(String name) {
        String path = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
        return VANILLA_DIMENSIONS.contains(path);
    }

    private static int executeDelete(CommandContext<CommandSourceStack> ctx, String name, boolean confirmed) {
        if (!isOp(ctx.getSource())) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.grant.no_permission"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        WorldConfigStorage storage = WorldManager.getStorage(server);

        if (isVanillaDimension(name)) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.delete.vanilla_forbidden", name));
            return 0;
        }

        if (!storage.hasWorld(name)) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.delete.not_found", name));
            return 0;
        }

        if (!confirmed) {
            ctx.getSource().sendSuccess(
                () -> Component.translatable("moreworld.command.delete.confirm", name),
                false
            );
            return 0;
        }

        String error = WorldManager.deleteWorld(server, name);
        if (error != null) {
            ctx.getSource().sendFailure(Component.literal(error));
            return 0;
        }

        storage.removeWorld(name);
        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.delete.success", name),
            true
        );
        return 1;
    }

    private static int executeTeleport(CommandContext<CommandSourceStack> ctx, String worldName, Collection<ServerPlayer> targets, Vec3 pos, boolean withSpawn) {
        MinecraftServer server = ctx.getSource().getServer();

        ResourceKey<Level> key = switch (worldName) {
            case "overworld" -> Level.OVERWORLD;
            case "the_nether" -> Level.NETHER;
            case "the_end" -> Level.END;
            default -> WorldManager.getDimensionKey(worldName);
        };

        ServerLevel targetLevel = server.getLevel(key);
        if (targetLevel == null) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.tp.not_found", worldName));
            return 0;
        }

        ServerPlayer sourcePlayer = ctx.getSource().getPlayer();
        boolean isAdmin = ctx.getSource().permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS));

        for (ServerPlayer target : targets) {
            boolean isSelfTp = sourcePlayer != null && sourcePlayer.getUUID().equals(target.getUUID());

            if (!isAdmin && !isSelfTp) {
                ctx.getSource().sendFailure(Component.translatable("moreworld.command.tp.no_permission_others"));
                return 0;
            }

            if (!isAdmin) {
                TpCountStorage tpCounts = WorldManager.getTpCountStorage(server);
                String uuid = target.getUUID().toString();
                if (!tpCounts.consumeOne(uuid)) {
                    int remaining = tpCounts.getCount(uuid);
                    ctx.getSource().sendFailure(Component.translatable("moreworld.command.tp.no_count", remaining));
                    return 0;
                }
            }

            WorldManager.savePlayerPosition(target);

            if (pos != null) {
                WorldManager.teleportToLevelAt(target, targetLevel, pos.x, pos.y, pos.z, target.getXRot(), target.getYRot());
            } else if (withSpawn) {
                WorldSpawnStorage spawnStorage = WorldManager.getSpawnStorage(server);
                WorldSpawnStorage.SpawnPos spawnPos = spawnStorage.getSpawn(worldName);
                if (spawnPos != null) {
                    WorldManager.teleportToLevelAt(target, targetLevel, spawnPos.x(), spawnPos.y(), spawnPos.z(), spawnPos.xRot(), spawnPos.yRot());
                } else {
                    WorldManager.teleportToLevel(target, targetLevel);
                }
            } else {
                PlayerPositionStorage storage = WorldManager.getPositionStorage(server);
                String uuid = target.getUUID().toString();
                String dim = key.identifier().toString();
                PlayerPositionStorage.SavedPosition saved = storage.getPosition(uuid, dim);

                if (saved != null) {
                    WorldManager.teleportToLevelAt(target, targetLevel, saved.x(), saved.y(), saved.z(), saved.xRot(), saved.yRot());
                } else {
                    WorldSpawnStorage spawnStorage = WorldManager.getSpawnStorage(server);
                    WorldSpawnStorage.SpawnPos spawnPos = spawnStorage.getSpawn(worldName);
                    if (spawnPos != null) {
                        WorldManager.teleportToLevelAt(target, targetLevel, spawnPos.x(), spawnPos.y(), spawnPos.z(), spawnPos.xRot(), spawnPos.yRot());
                    } else {
                        WorldManager.teleportToLevel(target, targetLevel);
                    }
                }
            }
        }

        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.tp.success", worldName),
            false
        );
        return 1;
    }

    private static int executeSetSpawn(CommandContext<CommandSourceStack> ctx, String worldName, Vec3 pos) {
        MinecraftServer server = ctx.getSource().getServer();
        WorldSpawnStorage spawnStorage = WorldManager.getSpawnStorage(server);
        ServerPlayer player = ctx.getSource().getPlayer();
        float xRot = player != null ? player.getXRot() : 0f;
        float yRot = player != null ? player.getYRot() : 0f;
        spawnStorage.setSpawn(worldName, pos.x, pos.y, pos.z, xRot, yRot);
        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.setspawn.success", worldName, String.format("%.1f %.1f %.1f", pos.x, pos.y, pos.z)),
            true
        );
        return 1;
    }

    private static int executeRmSpawn(CommandContext<CommandSourceStack> ctx, String worldName) {
        MinecraftServer server = ctx.getSource().getServer();
        WorldSpawnStorage spawnStorage = WorldManager.getSpawnStorage(server);
        spawnStorage.removeSpawn(worldName);
        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.rmspawn.success", worldName),
            true
        );
        return 1;
    }

    private static int executeList(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        List<WorldConfig> worlds = WorldManager.getStorage(server).getWorlds();

        if (worlds.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.list.empty"), false);
            return 1;
        }

        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.list.header", worlds.size()),
            false
        );

        for (WorldConfig config : worlds) {
            ResourceKey<Level> key = WorldManager.getDimensionKey(config.name());
            ServerLevel level = server.getLevel(key);
            int playerCount = level != null ? level.players().size() : 0;
            ctx.getSource().sendSuccess(
                () -> Component.translatable("moreworld.command.list.entry", config.name(), config.generator(), String.valueOf(config.seed()), playerCount),
                false
            );
        }

        return 1;
    }

    private static int executeInfo(CommandContext<CommandSourceStack> ctx, String name) {
        MinecraftServer server = ctx.getSource().getServer();
        WorldConfigStorage storage = WorldManager.getStorage(server);
        WorldConfig config = storage.getWorld(name);

        if (config == null) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.info.not_found", name));
            return 0;
        }

        ResourceKey<Level> key = WorldManager.getDimensionKey(name);
        ServerLevel level = server.getLevel(key);

        ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.info.header", name), false);
        ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.info.generator", config.generator()), false);
        ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.info.seed", String.valueOf(config.seed())), false);

        if (level != null) {
            int playerCount = level.players().size();
            ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.info.players", playerCount), false);
        }

        return 1;
    }

    private static int executeReload(CommandContext<CommandSourceStack> ctx) {
        if (!isOp(ctx.getSource())) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.grant.no_permission"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        WorldConfigStorage storage = WorldManager.getStorage(server);
        int count = storage.getWorlds().size();

        if (count == 0) {
            ctx.getSource().sendSuccess(() -> Component.translatable("moreworld.command.reload.nothing"), false);
            return 1;
        }

        WorldManager.rebuildAllWorlds(server);
        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.reload.success", count),
            true
        );
        return 1;
    }

    private static int executeGrant(CommandContext<CommandSourceStack> ctx, ServerPlayer target, long count) {
        if (!isOp(ctx.getSource())) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.grant.no_permission"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        TpCountStorage tpCounts = WorldManager.getTpCountStorage(server);
        String uuid = target.getUUID().toString();
        tpCounts.addCount(uuid, (int) count);
        int total = tpCounts.getCount(uuid);
        ctx.getSource().sendSuccess(
            () -> Component.translatable("moreworld.command.grant.success", target.getName().getString(), count, total),
            true
        );
        return 1;
    }

    private static int executeDeprive(CommandContext<CommandSourceStack> ctx, ServerPlayer target, long count) {
        if (!isOp(ctx.getSource())) {
            ctx.getSource().sendFailure(Component.translatable("moreworld.command.deprive.no_permission"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        TpCountStorage tpCounts = WorldManager.getTpCountStorage(server);
        String uuid = target.getUUID().toString();

        if (count < 0) {
            tpCounts.setCount(uuid, 0);
            ctx.getSource().sendSuccess(
                () -> Component.translatable("moreworld.command.deprive.success_all", target.getName().getString()),
                true
            );
        } else {
            int current = tpCounts.getCount(uuid);
            int newCount = Math.max(0, current - (int) count);
            tpCounts.setCount(uuid, newCount);
            ctx.getSource().sendSuccess(
                () -> Component.translatable("moreworld.command.deprive.success", target.getName().getString(), count, newCount),
                true
            );
        }
        return 1;
    }
}
