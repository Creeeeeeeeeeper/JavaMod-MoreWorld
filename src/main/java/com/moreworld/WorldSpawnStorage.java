package com.moreworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

public class WorldSpawnStorage extends SavedData {
    public static final Codec<SpawnPos> SPAWN_CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.DOUBLE.fieldOf("x").forGetter(SpawnPos::x),
            Codec.DOUBLE.fieldOf("y").forGetter(SpawnPos::y),
            Codec.DOUBLE.fieldOf("z").forGetter(SpawnPos::z),
            Codec.FLOAT.fieldOf("xRot").forGetter(SpawnPos::xRot),
            Codec.FLOAT.fieldOf("yRot").forGetter(SpawnPos::yRot)
        ).apply(i, SpawnPos::new)
    );

    public static final Codec<WorldSpawnStorage> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.unboundedMap(Codec.STRING, SPAWN_CODEC)
                .fieldOf("spawns")
                .forGetter(s -> s.spawns)
        ).apply(i, WorldSpawnStorage::new)
    );

    public static final SavedDataType<WorldSpawnStorage> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MoreWorldMod.MOD_ID, "world_spawns"),
        WorldSpawnStorage::new,
        WorldSpawnStorage.CODEC,
        null
    );

    private final Map<String, SpawnPos> spawns;

    public WorldSpawnStorage() {
        this(new HashMap<>());
    }

    public WorldSpawnStorage(Map<String, SpawnPos> spawns) {
        this.spawns = new HashMap<>(spawns);
    }

    public SpawnPos getSpawn(String worldName) {
        return spawns.get(worldName);
    }

    public void setSpawn(String worldName, double x, double y, double z, float xRot, float yRot) {
        spawns.put(worldName, new SpawnPos(x, y, z, xRot, yRot));
        this.setDirty();
    }

    public void removeSpawn(String worldName) {
        spawns.remove(worldName);
        this.setDirty();
    }

    public record SpawnPos(double x, double y, double z, float xRot, float yRot) {}
}
