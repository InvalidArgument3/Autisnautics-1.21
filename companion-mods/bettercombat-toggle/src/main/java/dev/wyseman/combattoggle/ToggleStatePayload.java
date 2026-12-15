package dev.wyseman.combattoggle;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client -> server: which combat system the sending player currently uses. */
public record ToggleStatePayload(boolean betterCombat) implements CustomPacketPayload {
    public static final Type<ToggleStatePayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(CombatToggle.MODID, "state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleStatePayload> STREAM_CODEC =
        ByteBufCodecs.BOOL.map(ToggleStatePayload::new, ToggleStatePayload::betterCombat).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
