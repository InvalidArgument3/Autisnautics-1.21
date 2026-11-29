package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.api.recipes.IManaweavePattern;
import com.mna.blocks.tileentities.ManaweavingAltarTile;
import com.mna.capabilities.playerdata.magic.PlayerMagicProvider;
import com.mna.capabilities.playerdata.progression.PlayerProgressionProvider;
import com.mna.entities.EntityInit;
import com.mna.entities.manaweaving.Manaweave;
import com.mna.events.EventDispatcher;
import com.mna.items.manaweaving.ItemManaweaverWand;
import com.mna.network.messages.BaseServerMessage;
import com.mna.recipes.manaweaving.ManaweavingPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import com.mna.port.capabilities.Opt;
import com.mna.port.capabilities.Opt;
import com.mna.port.ItemHelper;

public class ManaweavePatternDrawnMessage extends BaseServerMessage {
    private ResourceLocation patternID;
    private Vec3 position;
    private InteractionHand hand;
    private int ticksDrawn;

    public ManaweavePatternDrawnMessage(ResourceLocation patternID, Vec3 position, InteractionHand hand, int ticksDrawn) {
        this.patternID = patternID;
        this.position = position;
        this.hand = hand;
        this.ticksDrawn = ticksDrawn;
        this.messageIsValid = true;
    }

    public ManaweavePatternDrawnMessage() {
        this.messageIsValid = false;
    }

    public ResourceLocation getPatternID() {
        return this.patternID;
    }

    public Vec3 getPosition() {
        return this.position;
    }

    public int getTicksDrawn() {
        return this.ticksDrawn;
    }

    public InteractionHand getHand() {
        return this.hand;
    }

    public static ManaweavePatternDrawnMessage decode(FriendlyByteBuf buf) {
        ManaweavePatternDrawnMessage msg = new ManaweavePatternDrawnMessage();

        try {
            msg.patternID = buf.readResourceLocation();
            msg.position = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            msg.hand = InteractionHand.values()[buf.readInt()];
            msg.ticksDrawn = buf.readInt();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading ManaweavePatternDrawnMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static void encode(ManaweavePatternDrawnMessage msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.getPatternID());
        buf.writeDouble(msg.getPosition().x);
        buf.writeDouble(msg.getPosition().y);
        buf.writeDouble(msg.getPosition().z);
        buf.writeInt(msg.getHand().ordinal());
        buf.writeInt(msg.getTicksDrawn());
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        BlockPos messagePos = BlockPos.containing(this.getPosition());
        if (player.level().isLoaded(messagePos)) {
            Recipe<?> pattern = (Recipe<?>)player.level().getRecipeManager().byKey(this.getPatternID()).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null);
            if (pattern instanceof IManaweavePattern) {
                if (EventDispatcher.DispatchManaweavePatternDrawn((IManaweavePattern)pattern, player)) {
                    BlockPos storedPos = ItemManaweaverWand.getStoredBlockPos(player.getItemInHand(this.getHand()));
                    ManaweavingAltarTile tile = null;
                    if (storedPos != null && storedPos.distSqr(messagePos) <= 64.0) {
                        BlockEntity worldTile = player.level().getBlockEntity(storedPos);
                        if (worldTile != null && worldTile instanceof ManaweavingAltarTile) {
                            tile = (ManaweavingAltarTile)worldTile;
                        }
                    }

                    if (tile == null) {
                        Entity weave = EntityInit.MANAWEAVE_ENTITY.get().create(player.level());
                        if (weave != null) {
                            weave.moveTo(this.getPosition().x, this.getPosition().y, this.getPosition().z, 0.0F, 0.0F);
                            if (weave instanceof Manaweave manaweave) {
                                manaweave.setPattern(this.getPatternID());
                                manaweave.setCaster(player, this.getHand());
                                manaweave.setManuallyDrawn();
                                manaweave.setManaRefunded(this.getTicksDrawn());
                            }

                            player.level().addFreshEntity(weave);
                        }
                    } else {
                        tile.pushPattern((ManaweavingPattern)pattern, player);
                    }

                    Opt.of(PlayerProgressionProvider.get(player))
                        .ifPresent(p -> Opt.of(PlayerMagicProvider.get(player)).ifPresent(m -> m.addMagicXP(3, player, p)));
                    ItemHelper.hurtAndBreak(player.getMainHandItem(), 1, player, i -> {});
                }
            }
        }
    }
}
