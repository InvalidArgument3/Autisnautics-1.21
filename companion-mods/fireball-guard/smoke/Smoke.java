package dev.autis;

import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid = "fireballguard")
public class Smoke {
    static SmallFireball shot(ServerLevel level, UUID owner) {
        var ball = new SmallFireball(EntityType.SMALL_FIREBALL, level);
        ball.setPos(level.getSharedSpawnPos().getCenter().add(0, 50, 0));
        CompoundTag tag = ball.saveWithoutId(new CompoundTag());
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("HasBeenShot", true);
        ball.load(tag);
        return ball;
    }

    @SubscribeEvent
    public static void run(ServerStartedEvent event) {
        var level = event.getServer().overworld();
        var owner = UUID.randomUUID();
        var batch = IntStream.range(0, 1024).mapToObj(i -> shot(level, owner)).toList();
        level.addLegacyChunkEntities(batch.stream().map(net.minecraft.world.entity.Entity.class::cast));
        var kept = batch.stream().filter(b -> level.getEntity(b.getUUID()) == b).toList();
        if (kept.size() != 24 || level.addFreshEntity(shot(level, owner)))
            throw new AssertionError("kept " + kept.size());
        kept.forEach(SmallFireball::discard);
        for (UUID id : new UUID[]{owner, UUID.randomUUID(), null}) {
            var ball = shot(level, id);
            if (!level.addFreshEntity(ball)) throw new AssertionError("control rejected");
            ball.discard();
        }
        System.out.println("PASS 1024 loaded, 24 retained, overflow blocked, controls admitted");
        event.getServer().halt(false);
    }
}
