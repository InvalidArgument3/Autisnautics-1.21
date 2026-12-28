package dev.wyseman.portalmountfix;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.activestate.ActivePokemonState;
import com.cobblemon.mod.common.pokemon.activestate.SentOutState;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import com.cobblemon.mod.common.net.messages.client.pokemon.update.evolution.ClientboundSeatAssignmentPacket;
import net.neoforged.fml.ModList;

import java.util.function.Consumer;

/** Keep optional Cobblemon classes out of the class loader when the mod is absent. */
public final class CobblemonPortalBridge {
    private CobblemonPortalBridge() {}

    public static void transferLivePokemon(Entity source, Entity destination) {
        if (ModList.get().isLoaded("cobblemon")) Pokemon.rebind(source, destination);
    }

    public static Consumer<Entity> captureRide(Entity vehicle) {
        return ModList.get().isLoaded("cobblemon") ? Pokemon.capture(vehicle) : null;
    }

    public static void syncSeats(ServerPlayer player, Entity vehicle) {
        if (vehicle.getPassengers().size() > 1 && ModList.get().isLoaded("cobblemon"))
            Pokemon.syncSeats(player, vehicle);
    }

    private static final class Pokemon {
        static void syncSeats(ServerPlayer player, Entity vehicle) {
            if (!(vehicle instanceof PokemonEntity mon)) return;
            var seats = new java.util.LinkedHashMap<String, Integer>();
            mon.getOccupiedSeats().forEach((seat, rider) -> {
                if (rider != null && rider.getVehicle() == mon) seats.put(seat.getLocator(), rider.getId());
            });
            if (seats.size() == mon.getPassengers().size())
                new ClientboundSeatAssignmentPacket(mon.getId(), seats).sendToPlayer(player);
        }

        // Before removing the source, point its live party record at the destination.
        // Otherwise PokemonEntity.remove recalls the mount into its ball.
        static void rebind(Entity source, Entity destination) {
            if (!(source instanceof PokemonEntity old) || !(destination instanceof PokemonEntity next)) return;
            var pokemon = old.getPokemon();
            next.setPokemon(pokemon);
            if (pokemon.getState() instanceof SentOutState sent) {
                sent.update(next);
            } else if (pokemon.getState() instanceof ActivePokemonState) {
                pokemon.setState(new SentOutState(next));
            }
        }

        // Removing the last rider resets the controller. Use Cobblemon's own state codec
        // so flying, swimming and ground behaviours keep their respective fields.
        static Consumer<Entity> capture(Entity vehicle) {
            if (!(vehicle instanceof PokemonEntity mon) || mon.getRidingController() == null) return null;
            var context = mon.getRidingController().getContext();
            if (context == null) return null;
            var behaviour = context.getBehaviour();
            var id = mon.getUUID();
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            byte[] state;
            try {
                context.getState().encode(buffer);
                state = new byte[buffer.readableBytes()];
                buffer.readBytes(state);
            } finally {
                buffer.release();
            }
            return entity -> {
                if (!(entity instanceof PokemonEntity next) || !id.equals(next.getUUID()) || !next.isVehicle()) return;
                var controller = next.getRidingController();
                if (controller == null) return;
                if (controller.getContext() == null || !behaviour.equals(controller.getContext().getBehaviour())) {
                    controller.changeBehaviour(behaviour);
                }
                var current = controller.getContext();
                if (current == null || !behaviour.equals(current.getBehaviour())) return;
                var saved = new FriendlyByteBuf(Unpooled.wrappedBuffer(state));
                try {
                    current.getState().decode(saved);
                } finally {
                    saved.release();
                }
            };
        }
    }
}
