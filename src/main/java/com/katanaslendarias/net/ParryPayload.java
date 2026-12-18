package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** client -> server: the guard key went down, for the perfect parry */
public record ParryPayload() implements CustomPacketPayload {
    public static final Type<ParryPayload> TYPE = new Type<>(KatanasLendarias.id("parry"));
    public static final StreamCodec<ByteBuf, ParryPayload> CODEC = StreamCodec.unit(new ParryPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
