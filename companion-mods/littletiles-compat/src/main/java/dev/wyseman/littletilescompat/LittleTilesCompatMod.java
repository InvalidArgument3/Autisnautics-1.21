package dev.wyseman.littletilescompat;

import com.simibubi.create.api.contraption.transformable.MovedBlockTransformerRegistries;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import team.creative.creativecore.common.util.math.base.Axis;
import team.creative.littletiles.LittleTilesRegistry;
import team.creative.littletiles.common.block.entity.BETiles;
import team.creative.littletiles.common.math.transformation.LittleBlockTransformer;

@Mod("littletilescompat")
public class LittleTilesCompatMod {

    public LittleTilesCompatMod(IEventBus modEventBus) {
        modEventBus.addListener(this::onCommonSetup);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MovedBlockTransformerRegistries.BlockEntityTransformer transformer =
                LittleTilesCompatMod::transformLittleTiles;
            MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS.register(
                LittleTilesRegistry.BE_TILES_TYPE.get(), transformer);
            MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS.register(
                LittleTilesRegistry.BE_TILES_TYPE_RENDERED.get(), transformer);
        });
    }

    private static void transformLittleTiles(BlockEntity be, StructureTransform transform) {
        if (!(be instanceof BETiles beTiles)) {
            return;
        }
        if (transform.mirror != null && transform.mirror != Mirror.NONE) {
            LittleBlockTransformer.mirror(beTiles, Axis.getMirrorAxis(transform.mirror));
        }
        if (transform.rotation != null && transform.rotation != Rotation.NONE) {
            int count = transform.rotation.ordinal();
            var ccRotation = team.creative.creativecore.common.util.math.transformation.Rotation.getRotation(
                Axis.get(transform.rotationAxis), true);
            LittleBlockTransformer.rotate(beTiles, ccRotation, count);
        }
        beTiles.updateTiles();
    }
}
