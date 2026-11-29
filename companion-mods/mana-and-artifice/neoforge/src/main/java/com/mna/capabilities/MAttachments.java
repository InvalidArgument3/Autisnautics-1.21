package com.mna.capabilities;

import com.mna.api.capabilities.IChunkMagic;
import com.mna.api.capabilities.IPlayerMagic;
import com.mna.api.capabilities.IPlayerProgression;
import com.mna.api.capabilities.IPlayerRoteSpells;
import com.mna.api.capabilities.IWorldMagic;
import com.mna.capabilities.chunkdata.ChunkMagic;
import com.mna.capabilities.chunkdata.ChunkMagicProvider;
import com.mna.capabilities.entity.MAPFX;
import com.mna.capabilities.entity.MAPFXProvider;
import com.mna.capabilities.particles.ParticleAura;
import com.mna.capabilities.particles.ParticleAuraProvider;
import com.mna.capabilities.playerdata.magic.PlayerMagic;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgression;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpells;
import com.mna.capabilities.playerdata.rote.PlayerRoteSpellsProvider;
import com.mna.capabilities.worlddata.WorldMagic;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.port.DeferredRegister;
import com.mna.port.RegistryObject;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * M&A's per-object state as NeoForge data attachments.
 *
 * <p>1.20.1 modelled this with Forge capabilities plus AttachCapabilitiesEvent; NeoForge 1.21.1
 * wants AttachmentTypes for exactly this case (docs/neoforge-1.21.1/datastorage-attachments.md),
 * which also gives serialization and player-death copying for free.
 */
public final class MAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "mna");

    public static final RegistryObject<AttachmentType<IPlayerMagic>> PLAYER_MAGIC =
            ATTACHMENT_TYPES.register("player_magic",
                    () -> AttachmentType.builder(() -> (IPlayerMagic) new PlayerMagic())
                            .serialize(new PlayerMagicProvider.Serializer())
                            .copyOnDeath()
                            .build());

    public static final RegistryObject<AttachmentType<IPlayerProgression>> PROGRESSION =
            ATTACHMENT_TYPES.register("progression",
                    () -> AttachmentType.builder(() -> (IPlayerProgression) new PlayerProgression())
                            .serialize(new PlayerProgressionProvider.Serializer())
                            .copyOnDeath()
                            .build());

    public static final RegistryObject<AttachmentType<IPlayerRoteSpells>> ROTE_SPELLS =
            ATTACHMENT_TYPES.register("rote_spells",
                    () -> AttachmentType.builder(() -> (IPlayerRoteSpells) new PlayerRoteSpells())
                            .serialize(new PlayerRoteSpellsProvider.Serializer())
                            .copyOnDeath()
                            .build());

    public static final RegistryObject<AttachmentType<MAPFX>> MAPFX =
            ATTACHMENT_TYPES.register("pfx",
                    () -> AttachmentType.builder(() -> new MAPFX())
                            .serialize(new MAPFXProvider.Serializer())
                            .build());

    public static final RegistryObject<AttachmentType<ParticleAura>> PARTICLE_AURA =
            ATTACHMENT_TYPES.register("particle_aura",
                    () -> AttachmentType.builder(() -> new ParticleAura())
                            .serialize(new ParticleAuraProvider.Serializer())
                            .build());

    public static final RegistryObject<AttachmentType<IChunkMagic>> CHUNK_MAGIC =
            ATTACHMENT_TYPES.register("chunk_magic",
                    () -> AttachmentType.builder(() -> (IChunkMagic) new ChunkMagic())
                            .serialize(new ChunkMagicProvider.Serializer())
                            .build());

    public static final RegistryObject<AttachmentType<IWorldMagic>> WORLD_MAGIC =
            ATTACHMENT_TYPES.register("world_magic",
                    () -> AttachmentType.builder(() -> (IWorldMagic) new WorldMagic())
                            .serialize(new WorldMagicProvider.Serializer())
                            .build());

    private MAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }
}
