package com.mna.loot.conditions;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.faction.IFaction;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import org.apache.commons.lang3.mutable.MutableBoolean;
import com.mna.port.capabilities.Opt;

public class PlayerFactionCheck implements LootItemCondition {
    public static final com.mojang.serialization.MapCodec<PlayerFactionCheck> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(
        inst -> inst.group(ResourceLocation.CODEC.fieldOf("faction").forGetter(c -> c.factionID)).apply(inst, PlayerFactionCheck::new)
    );
    public static final LootItemConditionType PLAYER_FACTION = new LootItemConditionType(CODEC);
    private final ResourceLocation factionID;

    private PlayerFactionCheck(ResourceLocation factionID) {
        this.factionID = factionID;
    }

    public LootItemConditionType getType() {
        return PLAYER_FACTION;
    }

    public boolean test(LootContext context) {
        Player lastPlayer = (Player)context.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        if (lastPlayer != null && this.factionID != null) {
            MutableBoolean factionMatch = new MutableBoolean(false);
            Opt.of(PlayerProgressionProvider.get(lastPlayer)).ifPresent(p -> {
                if (p.getAlliedFaction() != null) {
                    IFaction faction = Registries.Factions.get().getValue(this.factionID);
                    factionMatch.setValue(faction == p.getAlliedFaction());
                }
            });
            return factionMatch.booleanValue();
        } else {
            return false;
        }
    }
}
