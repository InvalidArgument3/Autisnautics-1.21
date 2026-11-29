package com.mna.port;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;

/**
 * Forge 1.20.1's {@code NetworkHooks.openScreen} is gone in NeoForge 1.21.1; menus are opened on the
 * player instead, with extra data written to a buffer.
 */
public final class Menus {

    private Menus() {}

    public static void openScreen(ServerPlayer player, MenuProvider provider) {
        player.openMenu(provider);
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        player.openMenu(provider, buf -> buf.writeBlockPos(pos));
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, FriendlyByteBuf extraData) {
        player.openMenu(provider, buf -> buf.writeBytes(extraData));
    }

    public static void openScreen(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> writer) {
        player.openMenu(provider, writer::accept);
    }

    public static SimpleMenuProvider simple(Component title, MenuProvider provider) {
        return new SimpleMenuProvider(provider, title);
    }
}
