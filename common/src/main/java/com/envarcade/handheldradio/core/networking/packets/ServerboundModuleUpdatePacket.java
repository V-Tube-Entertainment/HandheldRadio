package com.envarcade.handheldradio.core.networking.packets;

import com.envarcade.handheldradio.CommonSimpleRadio;
import com.envarcade.handheldradio.core.networking.CustomPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Sent when the player picks a different upgrade type in the Radiosmithing Station, retuning the blank modules
 * sitting in its bays.
 */
public record ServerboundModuleUpdatePacket(String module) implements CustomPacket {
    public static CustomPacketPayload.Type<ServerboundModuleUpdatePacket> TYPE = new CustomPacketPayload.Type<>(CommonSimpleRadio.id("module_update"));
    public static StreamCodec<RegistryFriendlyByteBuf, ServerboundModuleUpdatePacket> STREAM_CODEC = StreamCodec.ofMember(
            ServerboundModuleUpdatePacket::write, ServerboundModuleUpdatePacket::read
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(this.module);
    }

    public static ServerboundModuleUpdatePacket read(RegistryFriendlyByteBuf buffer) {
        return new ServerboundModuleUpdatePacket(buffer.readUtf());
    }
}
