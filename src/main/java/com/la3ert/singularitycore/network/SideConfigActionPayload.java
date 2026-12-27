package com.la3ert.singularitycore.network;

import com.la3ert.singularitycore.SingularityCore;
import com.la3ert.singularitycore.sideconfig.ISideConfigurable;
import com.la3ert.singularitycore.sideconfig.RelativeSide;
import com.la3ert.singularitycore.sideconfig.SideChannel;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SideConfigActionPayload(BlockPos pos, int action, int channelId, int sideId) implements CustomPacketPayload {
    public static final int ACTION_CYCLE_FWD = 0;
    public static final int ACTION_CYCLE_BWD = 1;
    public static final int ACTION_CLEAR_SIDE = 2;
    public static final int ACTION_TOGGLE_AUTO_IN = 3;
    public static final int ACTION_TOGGLE_AUTO_OUT = 4;
    public static final int ACTION_CLEAR_CHANNEL = 5;
    public static final int ACTION_RESET_CHANNEL_DEFAULT = 6;

    public static final CustomPacketPayload.Type<SideConfigActionPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SingularityCore.MOD_ID, "side_config_action"));

    public static final StreamCodec<ByteBuf, SideConfigActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SideConfigActionPayload::pos,
            ByteBufCodecs.VAR_INT, SideConfigActionPayload::action,
            ByteBufCodecs.VAR_INT, SideConfigActionPayload::channelId,
            ByteBufCodecs.VAR_INT, SideConfigActionPayload::sideId,
            SideConfigActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleServer(SideConfigActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player == null) {
                return;
            }
            Level level = player.level();
            BlockPos pos = payload.pos();
            if (!level.isLoaded(pos)) {
                return;
            }
            if (player.distanceToSqr(Vec3.atCenterOf(pos)) > 64.0) {
                return;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof ISideConfigurable configurable)) {
                return;
            }

            SideChannel channel = SideChannel.byId(payload.channelId());
            RelativeSide side = RelativeSide.byId(payload.sideId());

            switch (payload.action()) {
                case ACTION_CYCLE_FWD -> configurable.cycleSideMode(channel, side, false);
                case ACTION_CYCLE_BWD -> configurable.cycleSideMode(channel, side, true);
                case ACTION_CLEAR_SIDE -> configurable.clearSideMode(channel, side);
                case ACTION_TOGGLE_AUTO_IN -> configurable.toggleAutoInput(channel);
                case ACTION_TOGGLE_AUTO_OUT -> configurable.toggleAutoOutput(channel);
                case ACTION_CLEAR_CHANNEL -> configurable.resetChannel(channel, false);
                case ACTION_RESET_CHANNEL_DEFAULT -> configurable.resetChannel(channel, true);
                default -> {}
            }
        });
    }
}
