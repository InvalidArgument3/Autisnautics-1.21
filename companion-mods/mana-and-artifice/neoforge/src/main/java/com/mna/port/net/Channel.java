package com.mna.port.net;

import com.mna.network.messages.IMAMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Forge 1.20.1's {@code SimpleChannel} on top of the NeoForge 1.21.1 payload system.
 *
 * <p>The mod registers its ~80 messages as {@code (id, class, encode, decode, handler)}; that shape is
 * kept here. A single payload carries {@code [varint id][message bytes]}: the sender writes with the
 * message's static encoder, the receiver looks the id up, decodes with the matching static decoder and
 * runs the handler on the main thread (docs/neoforge-1.21.1/networking-payload.md).
 */
public final class Channel {

    public static final Channel NETWORK = new Channel(ResourceLocation.fromNamespaceAndPath("mna", "main"), "1");
    public static final String PROTOCOL_VERSION = "1";

    private record Entry(BiConsumer<IMAMessage, FriendlyByteBuf> encoder,
                         Function<FriendlyByteBuf, IMAMessage> decoder,
                         BiConsumer<IMAMessage, Supplier<Context>> handler) {}

    private final ResourceLocation name;
    private final String version;
    private final Map<Integer, Entry> entries = new HashMap<>();
    private final Map<Class<?>, Integer> ids = new HashMap<>();

    public Channel(ResourceLocation name, String version) {
        this.name = name;
        this.version = version;
    }

    // ---- 1.20.1-shaped registration ----

    public <T extends IMAMessage> void registerMessage(int id, Class<T> type,
                                                       BiConsumer<T, FriendlyByteBuf> encoder,
                                                       Function<FriendlyByteBuf, T> decoder,
                                                       BiConsumer<T, Supplier<Context>> handler) {
        this.entries.put(id, new Entry(
                (message, buf) -> encoder.accept(type.cast(message), buf),
                buf -> type.cast(decoder.apply(buf)),
                (message, context) -> handler.accept(type.cast(message), context)));
        this.ids.put(type, id);
    }

    /** Hooked from the mod bus: {@link RegisterPayloadHandlersEvent}. */
    public void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(this.version);
        registrar.playBidirectional(Payload.TYPE, Payload.CODEC, this::dispatch);
    }

    private void dispatch(Payload payload, IPayloadContext context) {
        Entry entry = this.entries.get(payload.id());
        if (entry == null) {
            return;
        }
        Context ctx = new Context(context);
        context.enqueueWork(() -> entry.handler().accept(payload.message(), () -> ctx));
        ctx.setPacketHandled(true);
    }

    // ---- 1.21.1-shaped sending ----

    public void sendToPlayer(ServerPlayer player, IMAMessage message) {
        PacketDistributor.sendToPlayer(player, wrap(message));
    }

    public void sendToAll(IMAMessage message) {
        PacketDistributor.sendToAllPlayers(wrap(message));
    }

    public void sendToTrackingEntity(Entity entity, IMAMessage message) {
        PacketDistributor.sendToPlayersTrackingEntity(entity, wrap(message));
    }

    public void sendToTrackingEntityAndSelf(Entity entity, IMAMessage message) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, wrap(message));
    }

    public void sendToTrackingChunk(ServerLevel level, ChunkPos pos, IMAMessage message) {
        PacketDistributor.sendToPlayersTrackingChunk(level, pos, wrap(message));
    }

    public void sendToNear(ServerLevel level, Vec3 pos, double radius, IMAMessage message) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, radius, wrap(message));
    }

    public void sendToDimension(ServerLevel level, IMAMessage message) {
        PacketDistributor.sendToPlayersInDimension(level, wrap(message));
    }

    public void sendToServer(IMAMessage message) {
        PacketDistributor.sendToServer(wrap(message));
    }

    Payload wrap(IMAMessage message) {
        Integer id = this.ids.get(message.getClass());
        if (id == null) {
            throw new IllegalStateException("unregistered message " + message.getClass().getName());
        }
        return new Payload(id, message);
    }

    // ---- payload ----

    public record Payload(int id, IMAMessage message) implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<Payload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("mna", "message"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.id());
                    Entry entry = NETWORK.entries.get(payload.id());
                    if (entry != null) {
                        entry.encoder().accept(payload.message(), buf);
                    }
                },
                buf -> {
                    int id = buf.readVarInt();
                    Entry entry = NETWORK.entries.get(id);
                    return new Payload(id, entry == null ? null : entry.decoder().apply(buf));
                });

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
