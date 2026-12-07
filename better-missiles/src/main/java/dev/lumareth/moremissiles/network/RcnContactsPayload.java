package dev.lumareth.moremissiles.network;

import dev.lumareth.moremissiles.CreateBetterMissiles;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The aircraft a Radar Control Node's radar currently tracks, sent to a player whose HUD shows them (the AeroEngine
 * pilot helmet). Create Radars keeps its tracks on the server only, so the client needs them sent.
 */
public record RcnContactsPayload(BlockPos node, List<Contact> contacts) implements CustomPacketPayload {
    public static final Type<RcnContactsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreateBetterMissiles.MOD_ID, "rcn_contacts"));

    /**
     * @param ship   the tracked aircraft (Sable sub-level)
     * @param locked whether the node is locked onto it
     */
    public record Contact(UUID ship, double x, double y, double z, boolean locked) {
        public static final StreamCodec<ByteBuf, Contact> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Contact::ship,
                ByteBufCodecs.DOUBLE, Contact::x,
                ByteBufCodecs.DOUBLE, Contact::y,
                ByteBufCodecs.DOUBLE, Contact::z,
                ByteBufCodecs.BOOL, Contact::locked,
                Contact::new
        );

        public Vec3 position() {
            return new Vec3(x, y, z);
        }
    }

    public static final StreamCodec<ByteBuf, RcnContactsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RcnContactsPayload::node,
            Contact.STREAM_CODEC.apply(ByteBufCodecs.collection(ArrayList::new)), RcnContactsPayload::contacts,
            RcnContactsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RcnContactsPayload payload, IPayloadContext context) {
        RcnContactsCache.update(payload.node(), payload.contacts(), context.player().level().getGameTime());
    }
}
