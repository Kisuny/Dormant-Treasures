package dev.kisuny.dormant_treasures.network;

import dev.kisuny.dormant_treasures.DormantTreasures;
import dev.kisuny.dormant_treasures.treasure.Awakening;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FeedPayload() implements CustomPacketPayload {
    public static final FeedPayload INSTANCE = new FeedPayload();
    public static final Type<FeedPayload> TYPE = new Type<>(DormantTreasures.locate("feed"));
    public static final StreamCodec<ByteBuf, FeedPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (!context.player().isSpectator()) Awakening.feed((ServerPlayer) context.player());
    }
}
