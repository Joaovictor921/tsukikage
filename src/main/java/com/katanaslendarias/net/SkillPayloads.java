package com.katanaslendarias.net;

import com.katanaslendarias.KatanasLendarias;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** the samurai's skill tree between server and client */
public final class SkillPayloads {
    private SkillPayloads() {
    }

    /** server -> client: everything the tree knows about this player */
    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(KatanasLendarias.id("skills_sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::data);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** client -> server: learn this step */
    public record Learn(int node) implements CustomPacketPayload {
        public static final Type<Learn> TYPE = new Type<>(KatanasLendarias.id("skills_learn"));
        public static final StreamCodec<ByteBuf, Learn> CODEC = ByteBufCodecs.VAR_INT.map(Learn::new, Learn::node);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
