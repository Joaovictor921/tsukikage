package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** client -> server: the player is stepping back, so the left click opens the heavy string */
public record StancePayload(boolean back) implements CustomPacketPayload {
    public static final Type<StancePayload> TYPE = new Type<>(KatanasLendarias.id("stance"));
    public static final StreamCodec<ByteBuf, StancePayload> CODEC = ByteBufCodecs.BOOL.map(StancePayload::new, StancePayload::back);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
