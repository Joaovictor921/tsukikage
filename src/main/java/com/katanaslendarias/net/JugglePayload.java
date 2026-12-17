package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * server -> clients: an entity caught in a combo reacts to a blow.
 * pose: 0 thrown back, 1 folded, 2 spun, 3 rolled, 4 tumbling in the air, -1 free again; ticks: how long the reaction lasts
 */
public record JugglePayload(int entity, int pose, int ticks) implements CustomPacketPayload {
    public static final Type<JugglePayload> TYPE = new Type<>(KatanasLendarias.id("juggle"));
    public static final StreamCodec<ByteBuf, JugglePayload> CODEC = StreamCodec.of((b, p) -> {
        b.writeInt(p.entity);
        b.writeByte(p.pose);
        b.writeByte(p.ticks);
    }, b -> new JugglePayload(b.readInt(), b.readByte(), b.readByte()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
