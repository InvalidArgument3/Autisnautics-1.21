package com.mna.guide.recipe;

import com.mna.ManaAndArtifice;
import com.mna.api.guidebook.RecipeRendererBase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import net.minecraft.core.registries.BuiltInRegistries;

public class RecipeEntity extends RecipeRendererBase {
    private EntityType<?> _entity;
    private LivingEntity dummyEntity;

    public RecipeEntity(int xIn, int yIn) {
        super(xIn, yIn);
    }

    @Override
    protected void drawForeground(GuiGraphics pGuiGraphics, int x, int y, int mouseX, int mouseY, float partialTicks) {
        if (this.dummyEntity != null) {
            int scale = (int)(this.dummyEntity.getBoundingBox().getXsize() * 100.0);
            float bbHeight = Math.max((int)this.dummyEntity.getBoundingBox().getYsize(), 0.15F);
            Quaternionf quaternionf = new Quaternionf().rotateZ((float) Math.PI).rotateY((float)Math.toRadians(135.0));
            pGuiGraphics.pose().pushPose();
            pGuiGraphics.pose().translate(0.0F, 0.0F, 100.0F);
            InventoryScreen.renderEntityInInventory(
                pGuiGraphics,
                (int)(this.getX() / this.scale + this.width / 2 - 25.0F),
                (int)(this.getY() / this.scale + this.height / 2 + this.height * bbHeight / 4.0F),
                scale,
                new org.joml.Vector3f(),
                quaternionf,
                null,
                this.dummyEntity
            );
            pGuiGraphics.pose().popPose();
        }
    }

    @Override
    protected ResourceLocation backgroundTexture() {
        return null;
    }

    @Override
    protected void init_internal(ResourceLocation recipeLocation) {
        this._entity = BuiltInRegistries.ENTITY_TYPE.get(recipeLocation);
        if (this._entity != null) {
            Entity e = this._entity.create(ManaAndArtifice.instance.proxy.getClientWorld());
            if (e instanceof LivingEntity) {
                this.dummyEntity = (LivingEntity)e;
            } else {
                ManaAndArtifice.LOGGER
                    .warn(
                        "Passed in entity registration must be an instance of LivingEntity. "
                            + recipeLocation.toString()
                            + " is not!  This will not render in the codex."
                    );
            }
        }
    }

    @Override
    public int getTier() {
        return 0;
    }
}
