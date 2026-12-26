package dev.wyseman.treechopfix.mixin;

import ht.treechop.common.block.ChoppedLogBlock;
import ht.treechop.common.config.ConfigHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChoppedLogBlock.MyEntity.class, remap = false)
abstract class ChoppedLogEntityMixin extends BlockEntity {
    @Unique private static final String treechopfix$KEY = "treechopfix:original_state";
    @Unique private boolean treechopfix$needsSave;

    protected ChoppedLogEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow public abstract BlockState getOriginalState();

    // getUpdateTag calls saveWithoutMetadata, so packets carry the same state as disk.
    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void treechopfix$save(CompoundTag tag, HolderLookup.Provider lookup, CallbackInfo ci) {
        tag.put(treechopfix$KEY, NbtUtils.writeBlockState(getOriginalState()));
    }

    // Resolve before TreeChop compares hashes and requests a rerender.
    @Redirect(method = "loadAdditional", at = @At(value = "INVOKE",
            target = "Lht/treechop/common/block/ChoppedLogBlock$MyEntity;setOriginalState(Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void treechopfix$load(ChoppedLogBlock.MyEntity entity, BlockState legacy,
                                  CompoundTag tag, HolderLookup.Provider lookup) {
        boolean named = tag.contains(treechopfix$KEY);
        BlockState state = legacy;
        if (named) {
            CompoundTag saved = tag.getCompound(treechopfix$KEY);
            state = ResourceLocation.tryParse(saved.getString("Name")) == null
                    ? Blocks.AIR.defaultBlockState()
                    : NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), saved);
        }
        treechopfix$needsSave = !named;
        // Server datapacks and common config load before chunks. Use TreeChop's
        // tag-expanded set rather than inspecting the world at this position.
        var logs = ConfigHandler.COMMON.choppableBlocks.get();
        if (!logs.contains(state.getBlock())) {
            treechopfix$needsSave = true;
            state = Blocks.OAK_LOG.defaultBlockState();
            if (!named && tag.getInt("OriginalState") == 590490) {
                // Inferred from surrounding pine trees in the affected pack.
                var pine = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("regions_unexplored:pine_log"));
                if (logs.contains(pine)) state = pine.defaultBlockState();
            }
        }
        entity.setOriginalState(state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // During disk decode the entity has no level. Mark only its owning
        // chunk after attachment, without triggering TreeChop's sync broadcast.
        if (treechopfix$needsSave && level != null && !level.isClientSide) {
            level.blockEntityChanged(worldPosition);
            treechopfix$needsSave = false;
        }
    }
}
