package com.mna.gui.block;

import com.mna.ManaAndArtifice;
import com.mna.api.affinity.Affinity;
import com.mna.api.capabilities.IWellspringNodeRegistry;
import com.mna.api.capabilities.IWorldMagic;
import com.mna.capabilities.worlddata.WorldMagicProvider;
import com.mna.gui.GuiTextures;
import com.mna.gui.containers.block.ContainerEldrinFume;
import com.mna.network.ClientMessageDispatcher;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.mna.port.capabilities.Opt;

public class GuiEldrinFume extends SimpleWizardLabDeskGui<ContainerEldrinFume> {
    public GuiEldrinFume(ContainerEldrinFume container, Inventory inv, Component comp) {
        super(container, inv, Component.literal(""));
        this.imageWidth = 176;
        this.imageHeight = 158;
    }

    @Override
    public ResourceLocation texture() {
        return GuiTextures.WizardLab.ELDRIN_FUME;
    }

    @Override
    protected void renderBg(GuiGraphics pGuiGraphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBackground(pGuiGraphics, 0, 0, 0);
        if (ManaAndArtifice.instance.proxy.getGameTicks() % 20L == 0L) {
            ClientMessageDispatcher.sendRequestWellspringNetworkSyncMessage(false);
        }

        IWorldMagic magic = Opt.of(WorldMagicProvider.get(this.minecraft.level)).orElse(null);
        IWellspringNodeRegistry wsRegistry = null;
        if (magic != null) {
            wsRegistry = magic.getWellspringRegistry();
        }

        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        pGuiGraphics.blit(this.texture(), i, j, 0, 0, this.imageWidth, this.imageHeight);
        float motePct = ((ContainerEldrinFume)this.menu).getMotePctRemaining();
        pGuiGraphics.blit(this.texture(), this.leftPos + 58, this.topPos + 8, 196, 0, (int)(60.0F * motePct), 2);
        if (((ContainerEldrinFume)this.menu).isActive()) {
            float pct = ((ContainerEldrinFume)this.menu).getFuelPctRemaining();
            int progressHeight = 16 - (int)(16.0F * pct);
            pGuiGraphics.blit(this.texture(), this.leftPos + 79, this.topPos + 33 + 16 - progressHeight, 238, 18 - progressHeight, 20, progressHeight);
        }

        Affinity[] affinities = ((ContainerEldrinFume)this.menu).getGeneratingAffinities();
        int count = 0;

        for (Affinity toGenerate : affinities) {
            ItemStack affStack = GuiTextures.affinityIcons.get(toGenerate);
            if (!affStack.isEmpty()) {
                float scale = count > 0 ? 0.75F : 1.0F;
                float x = count == 0 ? 102.0F : 104.0F;
                float y = count == 0 ? 33.0F : (count == 1 ? 17.0F : 54.0F);
                pGuiGraphics.pose().pushPose();
                pGuiGraphics.pose().scale(scale, scale, scale);
                pGuiGraphics.renderItem(affStack, (int)((this.leftPos + x) / scale), (int)((this.topPos + y) / scale));
                pGuiGraphics.pose().popPose();
                int size = (int)(18.0F * scale);
                if (mouseX >= this.leftPos + x && mouseX <= this.leftPos + x + size && mouseY >= this.topPos + y && mouseY <= this.topPos + y + size) {
                    float mult = wsRegistry == null ? 1.0F : wsRegistry.getEldrinGenerationMultiplierFor(this.minecraft.player, toGenerate);
                    float powerPerSecond = ((ContainerEldrinFume)this.menu).getPowerPerSecond(toGenerate) * mult;
                    float generationRate = (float)(Math.floor(powerPerSecond * 10.0F) / 10.0);
                    pGuiGraphics.renderTooltip(
                        this.font, Component.translatable("gui.mna.fume.power_gen", new Object[]{generationRate, toGenerate.toString()}), mouseX, mouseY
                    );
                }

                count++;
            }
        }

        if (((ContainerEldrinFume)this.menu).isPowerFull(this.minecraft.level)
            && mouseX >= this.leftPos + (Integer)this.goButtonPos().getFirst()
            && mouseX <= this.leftPos + (Integer)this.goButtonPos().getFirst() + (Integer)this.goButtonSize().getFirst()
            && mouseY >= this.topPos + (Integer)this.goButtonPos().getSecond()
            && mouseY <= this.topPos + (Integer)this.goButtonPos().getSecond() + (Integer)this.goButtonSize().getSecond()) {
            String affinityNames = "";
            if (affinities.length == 1) {
                affinityNames = affinities[0].toString();
            } else {
                for (Affinity toGenerate : affinities) {
                    affinityNames = affinityNames + toGenerate.toString() + ", ";
                }

                affinityNames = affinityNames.substring(0, affinityNames.length() - 2);
            }

            pGuiGraphics.renderTooltip(this.font, Component.translatable("gui.mna.fume.power_full", new Object[]{affinityNames}), mouseX, mouseY);
        }
    }

    @Override
    protected Pair<Integer, Integer> goButtonPos() {
        return new Pair(63, 36);
    }

    @Override
    protected Pair<Integer, Integer> goButtonUV() {
        return new Pair(246, 18);
    }

    @Override
    protected Pair<Integer, Integer> goButtonSize() {
        return new Pair(10, 10);
    }

    @Override
    protected int goButtonHoverOffset() {
        return 0;
    }
}
