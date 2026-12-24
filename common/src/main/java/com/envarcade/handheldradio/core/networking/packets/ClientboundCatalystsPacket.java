package com.envarcade.handheldradio.core.networking.packets;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.central.Catalyst;
import com.envarcade.handheldradio.core.networking.CustomPacket;
import com.envarcade.handheldradio.core.registry.CatalystRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells a client which catalysts there are, as these come from the server's datapacks.
 */
public record ClientboundCatalystsPacket(List<Catalyst> catalysts) implements CustomPacket {
    public static CustomPacketPayload.Type<ClientboundCatalystsPacket> TYPE = new CustomPacketPayload.Type<>(CommonSimpleRadio.id("catalysts"));
    public static StreamCodec<RegistryFriendlyByteBuf, ClientboundCatalystsPacket> STREAM_CODEC = StreamCodec.ofMember(
            ClientboundCatalystsPacket::write, ClientboundCatalystsPacket::read
    );

    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM = ByteBufCodecs.registry(Registries.ITEM);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(catalysts.size());
        for (Catalyst catalyst : catalysts) {
            buffer.writeResourceLocation(catalyst.location);
            ITEM.encode(buffer, catalyst.associate);
            buffer.writeFloat(catalyst.efficiency);
        }
    }

    public static ClientboundCatalystsPacket read(RegistryFriendlyByteBuf buffer) {
        int count = buffer.readVarInt();
        List<Catalyst> catalysts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ResourceLocation location = buffer.readResourceLocation();
            Catalyst catalyst = new Catalyst(ITEM.decode(buffer)).setEfficiency(buffer.readFloat());
            catalyst.location = location;
            catalysts.add(catalyst);
        }
        return new ClientboundCatalystsPacket(catalysts);
    }

    public static void handle(ClientboundCatalystsPacket packet) {
        CatalystRegistry.replaceAll(packet.catalysts());
    }
}
