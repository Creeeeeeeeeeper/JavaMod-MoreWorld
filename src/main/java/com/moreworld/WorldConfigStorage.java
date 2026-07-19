package com.moreworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class WorldConfigStorage extends SavedData {
    public static final Codec<WorldConfigStorage> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            WorldConfig.CODEC.listOf().fieldOf("worlds").forGetter(s -> s.worlds)
        ).apply(i, WorldConfigStorage::new)
    );

    public static final SavedDataType<WorldConfigStorage> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MoreWorldMod.MOD_ID, "worlds"),
        WorldConfigStorage::new,
        WorldConfigStorage.CODEC,
        null
    );

    private final List<WorldConfig> worlds;

    public WorldConfigStorage() {
        this(new ArrayList<>());
    }

    public WorldConfigStorage(List<WorldConfig> worlds) {
        this.worlds = new ArrayList<>(worlds);
    }

    public List<WorldConfig> getWorlds() {
        return Collections.unmodifiableList(this.worlds);
    }

    public void addWorld(WorldConfig config) {
        this.worlds.add(config);
        this.setDirty();
    }

    public void removeWorld(String name) {
        this.worlds.removeIf(w -> w.name().equals(name));
        this.setDirty();
    }

    public WorldConfig getWorld(String name) {
        return this.worlds.stream()
            .filter(w -> w.name().equals(name))
            .findFirst()
            .orElse(null);
    }

    public boolean hasWorld(String name) {
        return this.worlds.stream().anyMatch(w -> w.name().equals(name));
    }
}
