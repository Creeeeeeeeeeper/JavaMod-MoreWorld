package com.moreworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

public class PlayerPositionStorage extends SavedData {
    public static final Codec<SavedPosition> POS_CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.STRING.fieldOf("dim").forGetter(SavedPosition::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(SavedPosition::x),
            Codec.DOUBLE.fieldOf("y").forGetter(SavedPosition::y),
            Codec.DOUBLE.fieldOf("z").forGetter(SavedPosition::z),
            Codec.FLOAT.fieldOf("xRot").forGetter(SavedPosition::xRot),
            Codec.FLOAT.fieldOf("yRot").forGetter(SavedPosition::yRot)
        ).apply(i, SavedPosition::new)
    );

    public static final Codec<PlayerPositionStorage> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.unboundedMap(Codec.STRING, POS_CODEC))
                .fieldOf("players")
                .forGetter(s -> s.positions)
        ).apply(i, PlayerPositionStorage::new)
    );

    public static final SavedDataType<PlayerPositionStorage> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MoreWorldMod.MOD_ID, "player_positions"),
        PlayerPositionStorage::new,
        PlayerPositionStorage.CODEC,
        null
    );

    private final Map<String, Map<String, SavedPosition>> positions;

    public PlayerPositionStorage() {
        this(new HashMap<>());
    }

    public PlayerPositionStorage(Map<String, Map<String, SavedPosition>> positions) {
        this.positions = new HashMap<>();
        for (var entry : positions.entrySet()) {
            this.positions.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
    }

    public void savePosition(String playerUuid, String dimension, double x, double y, double z, float xRot, float yRot) {
        positions.computeIfAbsent(playerUuid, k -> new HashMap<>())
            .put(dimension, new SavedPosition(dimension, x, y, z, xRot, yRot));
        this.setDirty();
    }

    public SavedPosition getPosition(String playerUuid, String dimension) {
        Map<String, SavedPosition> playerPositions = positions.get(playerUuid);
        if (playerPositions == null) return null;
        return playerPositions.get(dimension);
    }

    public void removePosition(String playerUuid, String dimension) {
        Map<String, SavedPosition> playerPositions = positions.get(playerUuid);
        if (playerPositions != null) {
            playerPositions.remove(dimension);
            if (playerPositions.isEmpty()) {
                positions.remove(playerUuid);
            }
            this.setDirty();
        }
    }

    public record SavedPosition(String dimension, double x, double y, double z, float xRot, float yRot) {}
}
