package com.moreworld;

import com.moreworld.mixin.MinecraftServerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.biome.Biome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

public class WorldManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(MoreWorldMod.MOD_ID);

    public static ResourceKey<Level> getDimensionKey(String name) {
        int colon = name.indexOf(':');
        if (colon >= 0) {
            String namespace = name.substring(0, colon);
            String path = name.substring(colon + 1);
            return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(namespace, path));
        }
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("minecraft", name));
    }

    public static String getNamespace(String name) {
        int colon = name.indexOf(':');
        if (colon >= 0) {
            return name.substring(0, colon);
        }
        return "minecraft";
    }

    public static ResourceKey<Level> getOverworldKey() {
        return Level.OVERWORLD;
    }

    public static ServerLevel createWorld(MinecraftServer server, WorldConfig config) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;

        ResourceKey<Level> dimensionKey = getDimensionKey(config.name());

        if (accessor.getLevels().containsKey(dimensionKey)) {
            LOGGER.warn("World '{}' already exists, returning existing.", config.name());
            return accessor.getLevels().get(dimensionKey);
        }

        HolderLookup.Provider registries = server.registryAccess();

        Holder<DimensionType> dimTypeHolder = getDimensionTypeHolder(registries, config.generator());
        ChunkGenerator generator = createGenerator(registries, config);

        LevelStem levelStem = new LevelStem(dimTypeHolder, generator);

        DerivedLevelData derivedLevelData = new DerivedLevelData(
            accessor.getWorldData(),
            accessor.getWorldData().overworldData()
        );

        long biomeZoomSeed = BiomeManager.obfuscateSeed(config.seed());

        ServerLevel newLevel = new ServerLevel(
            server,
            accessor.getExecutor(),
            accessor.getStorageSource(),
            derivedLevelData,
            dimensionKey,
            levelStem,
            false,
            biomeZoomSeed,
            List.of(),
            !"flat".equals(config.generator())
        );

        accessor.getLevels().put(dimensionKey, newLevel);

        LOGGER.info("Created world '{}' seed={} generator={} dimensionKey={}", config.name(), config.seed(), config.generator(), dimensionKey);
        LOGGER.info("Storage source: {}", accessor.getStorageSource().getLevelId());
        return newLevel;
    }

    private static Holder<DimensionType> getDimensionTypeHolder(HolderLookup.Provider registries, String generator) {
        var dimensions = registries.lookupOrThrow(Registries.LEVEL_STEM);
        return switch (generator) {
            case "nether" -> dimensions.getOrThrow(LevelStem.NETHER).value().type();
            case "end" -> dimensions.getOrThrow(LevelStem.END).value().type();
            default -> dimensions.getOrThrow(LevelStem.OVERWORLD).value().type();
        };
    }

    private static MultiNoiseBiomeSource createBiomeSourceFromPreset(HolderLookup.Provider registries, MultiNoiseBiomeSourceParameterList.Preset preset) {
        HolderLookup<Biome> biomeLookup = registries.lookupOrThrow(Registries.BIOME);
        MultiNoiseBiomeSourceParameterList paramList = new MultiNoiseBiomeSourceParameterList(preset, biomeLookup);
        Holder<MultiNoiseBiomeSourceParameterList> holder = Holder.direct(paramList);
        return MultiNoiseBiomeSource.createFromPreset(holder);
    }

    private static ChunkGenerator createGenerator(HolderLookup.Provider registries, WorldConfig config) {
        return switch (config.generator()) {
            case "flat" -> {
                FlatLevelGeneratorSettings flatSettings = FlatLevelGeneratorSettings.getDefault(
                    registries.lookupOrThrow(Registries.BIOME),
                    registries.lookupOrThrow(Registries.STRUCTURE_SET),
                    registries.lookupOrThrow(Registries.PLACED_FEATURE)
                );
                yield new FlatLevelSource(flatSettings);
            }
            case "nether" -> {
                Holder<NoiseGeneratorSettings> netherSettings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.NETHER);
                yield new NoiseBasedChunkGenerator(createBiomeSourceFromPreset(registries, MultiNoiseBiomeSourceParameterList.Preset.NETHER), netherSettings);
            }
            case "end" -> {
                Holder<NoiseGeneratorSettings> endSettings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.END);
                yield new NoiseBasedChunkGenerator(createBiomeSourceFromPreset(registries, MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD), endSettings);
            }
            default -> {
                Holder<NoiseGeneratorSettings> overworldSettings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
                yield new NoiseBasedChunkGenerator(createBiomeSourceFromPreset(registries, MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD), overworldSettings);
            }
        };
    }

    public static String deleteWorld(MinecraftServer server, String name) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        ResourceKey<Level> key = getDimensionKey(name);
        ServerLevel level = accessor.getLevels().get(key);

        if (level == null) {
            return null;
        }

        if (!level.players().isEmpty()) {
            return "Cannot delete world '" + name + "': " + level.players().size() + " player(s) still inside!";
        }

        try {
            level.close();
        } catch (Exception e) {
            LOGGER.error("Error closing level '{}': {}", name, e.getMessage());
        }
        accessor.getLevels().remove(key);

        try {
            Path dimPath = accessor.getStorageSource().getDimensionPath(key);
            if (Files.exists(dimPath)) {
                Files.walkFileTree(dimPath, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        Files.delete(file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                        Files.delete(dir);
                        return FileVisitResult.CONTINUE;
                    }
                });
                LOGGER.info("Deleted dimension folder: {}", dimPath);

                Path namespacePath = dimPath.getParent();
                if (namespacePath != null && Files.exists(namespacePath)) {
                    try (var stream = Files.list(namespacePath)) {
                        if (stream.findFirst().isEmpty()) {
                            Files.delete(namespacePath);
                            LOGGER.info("Deleted empty namespace folder: {}", namespacePath);
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error("Error deleting dimension folder for '{}': {}", name, e.getMessage());
        }

        LOGGER.info("Deleted world '{}'", name);
        return null;
    }

    public static void teleportPlayer(ServerPlayer player, String worldName) {
        MinecraftServer server = player.level().getServer();
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        ResourceKey<Level> key = getDimensionKey(worldName);
        ServerLevel targetLevel = accessor.getLevels().get(key);

        if (targetLevel == null) {
            throw new RuntimeException("World '" + worldName + "' not found!");
        }

        teleportToLevel(player, targetLevel);
    }

    public static void teleportToLevel(ServerPlayer player, ServerLevel targetLevel) {
        BlockPos spawnPos = new BlockPos(0, 64, 0);
        Vec3 spawnVec = Vec3.atBottomCenterOf(spawnPos);
        TeleportTransition transition = new TeleportTransition(
            targetLevel,
            spawnVec,
            player.getDeltaMovement(),
            player.getYRot(),
            player.getXRot(),
            TeleportTransition.DO_NOTHING
        );

        player.teleport(transition);
    }

    public static void teleportToLevelAt(ServerPlayer player, ServerLevel targetLevel, double x, double y, double z, float xRot, float yRot) {
        Vec3 pos = new Vec3(x, y, z);
        TeleportTransition transition = new TeleportTransition(
            targetLevel,
            pos,
            player.getDeltaMovement(),
            yRot,
            xRot,
            TeleportTransition.DO_NOTHING
        );

        player.teleport(transition);
    }

    public static PlayerPositionStorage getPositionStorage(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        return accessor.getSavedDataStorage().computeIfAbsent(PlayerPositionStorage.TYPE);
    }

    public static void savePlayerPosition(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        PlayerPositionStorage storage = getPositionStorage(server);
        String uuid = player.getUUID().toString();
        String dim = player.level().dimension().identifier().toString();
        storage.savePosition(uuid, dim,
            player.getX(), player.getY(), player.getZ(),
            player.getXRot(), player.getYRot());
    }

    public static WorldConfigStorage getStorage(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        return accessor.getSavedDataStorage().computeIfAbsent(WorldConfigStorage.TYPE);
    }

    public static TpCountStorage getTpCountStorage(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        return accessor.getSavedDataStorage().computeIfAbsent(TpCountStorage.TYPE);
    }

    public static WorldSpawnStorage getSpawnStorage(MinecraftServer server) {
        MinecraftServerAccessor accessor = (MinecraftServerAccessor) server;
        return accessor.getSavedDataStorage().computeIfAbsent(WorldSpawnStorage.TYPE);
    }

    public static void rebuildAllWorlds(MinecraftServer server) {
        WorldConfigStorage storage = getStorage(server);
        int count = 0;
        for (WorldConfig config : storage.getWorlds()) {
            try {
                createWorld(server, config);
                count++;
            } catch (Exception e) {
                LOGGER.error("Failed to rebuild world '{}': {}", config.name(), e.getMessage(), e);
            }
        }
        LOGGER.info("Rebuilt {}/{} custom worlds", count, storage.getWorlds().size());
    }
}
