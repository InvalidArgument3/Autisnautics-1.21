package dev.autis;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Collections;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("fireballguard")
public final class FireballGuard {
    // Eight complete captain volleys. Bound work before the first checkLeftOwner scan.
    private static final int LIMIT = 24;
    private final Map<UUID, Set<SmallFireball>> shots = new HashMap<>();

    public FireballGuard() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::join);
        NeoForge.EVENT_BUS.addListener(this::cleanup);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> shots.clear());
    }

    private void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.getEntity().getType() != EntityType.SMALL_FIREBALL
                || !(event.getEntity() instanceof SmallFireball ball)) return;

        // The shooter may load later. Use the serialized UUID without resolving an entity.
        if (ball.ownerUUID == null) return;
        Set<SmallFireball> active = shots.computeIfAbsent(ball.ownerUUID,
                id -> Collections.newSetFromMap(new WeakHashMap<>()));
        active.removeIf(SmallFireball::isRemoved);
        if (active.size() >= LIMIT && !active.contains(ball)) {
            event.setCanceled(true);
        } else {
            active.add(ball);
        }
    }

    private void cleanup(ServerTickEvent.Post event) {
        // Tracking can stop while the entity is still loaded. Only release removed shots.
        if (event.getServer().getTickCount() % 200 != 0) return;
        shots.values().removeIf(active -> {
            active.removeIf(SmallFireball::isRemoved);
            return active.isEmpty();
        });
    }
}
