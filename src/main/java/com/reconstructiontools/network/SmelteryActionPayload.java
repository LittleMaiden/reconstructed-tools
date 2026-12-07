package com.reconstructiontools.network;

import com.reconstructiontools.ReconstructionTools;
import com.reconstructiontools.smeltery.SmelteryMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SmelteryActionPayload(int containerId, int action, int value) implements CustomPacketPayload {
    public static final int SCROLL = 0;
    public static final int SELECT_FLUID = 1;

    public static final Type<SmelteryActionPayload> TYPE = new Type<>(ReconstructionTools.id("smeltery_action"));
    public static final StreamCodec<ByteBuf, SmelteryActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SmelteryActionPayload::containerId,
            ByteBufCodecs.VAR_INT, SmelteryActionPayload::action,
            ByteBufCodecs.VAR_INT, SmelteryActionPayload::value,
            SmelteryActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SmelteryActionPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof SmelteryMenu menu
                && menu.containerId == payload.containerId()
                && menu.stillValid(context.player())) {
            menu.handleAction(payload.action(), payload.value());
            menu.broadcastChanges();
        }
    }
}
