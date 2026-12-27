package com.la3ert.singularitycore.sideconfig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SideConfigCardData(int packedConfig, String sourceTranslationKey) {
    public static final Codec<SideConfigCardData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("packed").forGetter(SideConfigCardData::packedConfig),
                    Codec.STRING.fieldOf("source").forGetter(SideConfigCardData::sourceTranslationKey)
            ).apply(instance, SideConfigCardData::new));

    public static final StreamCodec<ByteBuf, SideConfigCardData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SideConfigCardData::packedConfig,
            ByteBufCodecs.STRING_UTF8, SideConfigCardData::sourceTranslationKey,
            SideConfigCardData::new
    );

    public MachineSideConfig toConfig() {
        return MachineSideConfig.fromPacked(packedConfig);
    }
}
