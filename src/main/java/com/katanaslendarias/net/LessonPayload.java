package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The current lesson is private to the player. Negative values are waiting states. */
public record LessonPayload(int step) implements CustomPacketPayload {
    public static final Type<LessonPayload> TYPE = new Type<>(KatanasLendarias.id("training"));
    public static final StreamCodec<ByteBuf, LessonPayload> CODEC =
        ByteBufCodecs.VAR_INT.map(LessonPayload::new, LessonPayload::step);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
