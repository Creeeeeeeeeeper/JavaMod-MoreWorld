package com.moreworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;

public class TpCountStorage extends SavedData {
    public static final Codec<TpCountStorage> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                .fieldOf("counts")
                .forGetter(s -> s.counts)
        ).apply(i, TpCountStorage::new)
    );

    public static final SavedDataType<TpCountStorage> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(MoreWorldMod.MOD_ID, "tp_counts"),
        TpCountStorage::new,
        TpCountStorage.CODEC,
        null
    );

    private final Map<String, Integer> counts;

    public TpCountStorage() {
        this(new HashMap<>());
    }

    public TpCountStorage(Map<String, Integer> counts) {
        this.counts = new HashMap<>(counts);
    }

    public int getCount(String playerUuid) {
        return counts.getOrDefault(playerUuid, 0);
    }

    public void addCount(String playerUuid, int amount) {
        counts.merge(playerUuid, amount, Integer::sum);
        this.setDirty();
    }

    public void setCount(String playerUuid, int amount) {
        if (amount <= 0) {
            counts.remove(playerUuid);
        } else {
            counts.put(playerUuid, amount);
        }
        this.setDirty();
    }

    public boolean consumeOne(String playerUuid) {
        int current = getCount(playerUuid);
        if (current <= 0) return false;
        setCount(playerUuid, current - 1);
        return true;
    }
}
