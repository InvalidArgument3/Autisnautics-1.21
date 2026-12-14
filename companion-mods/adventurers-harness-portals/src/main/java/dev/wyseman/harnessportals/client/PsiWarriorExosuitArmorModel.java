package dev.wyseman.harnessportals.client;

import dev.wyseman.harnessportals.AdventurersHarnessPortals;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Custom Psi-faithful Exosuit chestplate armor model for PsiWarriorHarnessItem,
 * matching vazkii.psi.client.model.ModelPsimetalExosuit's iconic silhouette:
 * - Cropped 9x7x6 tactical chestplate vest (pairs cleanly with Psimetal Exosuit leggings)
 * - Angled (+/- 10 deg) segmented shoulder pauldrons
 * - Sleek armored forearm bracers
 *
 * Uses a 64x64 armor texture (textures/models/armor/psi_warrior_layer_1.png) with
 * identical UV offsets to psimetal_exosuit.png (body @ 0,19; pauldron @ 0,32; bracer @ 0,44).
 */
public final class PsiWarriorExosuitArmorModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(AdventurersHarnessPortals.MOD_ID, "psi_warrior_exosuit_armor"),
            "main"
    );

    private static final float PAULDRON_TILT = 0.17453292F; // 10 degrees, matching ModelPsimetalExosuit

    public PsiWarriorExosuitArmorModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createArmorLayer() {
        CubeDeformation def = new CubeDeformation(0.01F);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);

        // Cropped tactical Exosuit chestplate (9x7x6, y = -0.5..6.5)
        root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(0, 19)
                        .addBox(-4.5F, -0.5F, -3.0F, 9.0F, 7.0F, 6.0F, def),
                PartPose.ZERO
        );

        // Left arm: forearm bracer + angled shoulder pauldron
        PartDefinition leftArm = root.addOrReplaceChild(
                "left_arm",
                CubeListBuilder.create().texOffs(0, 0).mirror(),
                PartPose.ZERO
        );
        PartDefinition armL = leftArm.addOrReplaceChild(
                "armL",
                CubeListBuilder.create()
                        .texOffs(0, 44).mirror()
                        .addBox(0.5F, 6.0F, -2.5F, 3.0F, 4.0F, 5.0F, def),
                PartPose.ZERO
        );
        armL.addOrReplaceChild(
                "armLpauldron",
                CubeListBuilder.create()
                        .texOffs(0, 32).mirror()
                        .addBox(1.0F, -2.5F, -2.5F, 3.0F, 7.0F, 5.0F, def),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -PAULDRON_TILT)
        );

        // Right arm: forearm bracer + angled shoulder pauldron
        PartDefinition rightArm = root.addOrReplaceChild(
                "right_arm",
                CubeListBuilder.create().texOffs(0, 0).mirror(),
                PartPose.ZERO
        );
        PartDefinition armR = rightArm.addOrReplaceChild(
                "armR",
                CubeListBuilder.create()
                        .texOffs(0, 44)
                        .addBox(-3.5F, 6.0F, -2.51F, 3.0F, 4.0F, 5.0F, def),
                PartPose.ZERO
        );
        armR.addOrReplaceChild(
                "armRpauldron",
                CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-4.0F, -2.5F, -2.5F, 3.0F, 7.0F, 5.0F, def),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, PAULDRON_TILT)
        );

        return LayerDefinition.create(mesh, 64, 64);
    }
}
