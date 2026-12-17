package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** client -> server: the attack button was pressed in the air, for the air string */
public record AirPayload() implements CustomPacketPayload {
    public static final Type<AirPayload> TYPE = new Type<>(KatanasLendarias.id("air"));
    public static final StreamCodec<ByteBuf, AirPayload> CODEC = StreamCodec.unit(new AirPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
