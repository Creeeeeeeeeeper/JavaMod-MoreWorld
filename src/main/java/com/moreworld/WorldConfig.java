package com.moreworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record WorldConfig(String name, long seed, String generator) {
    public static final Codec<WorldConfig> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(WorldConfig::name),
            Codec.LONG.fieldOf("seed").forGetter(WorldConfig::seed),
            Codec.STRING.fieldOf("generator").forGetter(WorldConfig::generator)
        ).apply(i, WorldConfig::new)
    );
}
