package com.murllo.beacon.mixin.client;

import com.google.common.collect.Ordering;
import com.murllo.beacon.BeaconRules;
import com.murllo.beacon.network.RenegadeBeaconEffectPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {
    @Unique
    private static final String RENEGADE_CONFIRM_TEXT =
        "If you renegade, this beacon effect will no longer affect you. For you to recover the beacon effect, you'll need to get within 100 blocks from the beacon or reactivate the beacon with another effect. Are you sure?";

    @Unique
    private Button murllo$renegadeButton;
    @Unique
    @Nullable
    private Holder<MobEffect> murllo$hoveredBeaconEffect;

    protected InventoryScreenMixin(InventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void murllo$initRenegadeButton(CallbackInfo ci) {
        this.murllo$hoveredBeaconEffect = null;
        this.murllo$renegadeButton = this.addRenderableWidget(Button.builder(Component.literal("X"), button -> {
            Holder<MobEffect> targetEffect = this.murllo$hoveredBeaconEffect;
            if (targetEffect == null || this.minecraft == null) {
                return;
            }
            InventoryScreen self = (InventoryScreen) (Object) this;
            this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    int effectId = BeaconMenu.encodeEffect(targetEffect);
                    PacketDistributor.sendToServer(new RenegadeBeaconEffectPayload(effectId));
                }
                if (this.minecraft != null) {
                    this.minecraft.setScreen(self);
                }
            }, Component.literal("Renegade Beacon Effect"), Component.literal(RENEGADE_CONFIRM_TEXT)));
        }).bounds(0, 0, 14, 14).tooltip(Tooltip.create(Component.literal("Renegade beacon effect"))).build());
        this.murllo$renegadeButton.visible = false;
        this.murllo$renegadeButton.active = false;
    }

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void murllo$updateRenegadeButton(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.murllo$renegadeButton == null || this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        Collection<MobEffectInstance> active = this.minecraft.player.getActiveEffects();
        if (active.isEmpty()) {
            this.murllo$hideRenegadeButton();
            return;
        }
        int effectLeft = this.leftPos + this.imageWidth + 2;
        int availableWidth = this.width - effectLeft;
        if (availableWidth < 32) {
            this.murllo$hideRenegadeButton();
            return;
        }
        boolean fullWidth = availableWidth >= 120;
        int boxWidth = fullWidth ? 120 : 32;
        List<MobEffectInstance> sorted = new ArrayList<>(Ordering.natural().sortedCopy(active));
        int stepY = sorted.size() > 5 ? 132 / (sorted.size() - 1) : 33;
        int y = this.topPos;
        for (MobEffectInstance inst : sorted) {
            boolean isBeaconEffect = inst.isAmbient() && BeaconRules.findEffectSpec(inst.getEffect()) != null;
            if (isBeaconEffect) {
                int btnX = effectLeft + boxWidth + 2;
                int btnY = y + 9;
                if (btnX + 14 > this.width) {
                    btnX = effectLeft + boxWidth - 16;
                }
                boolean nearEffect = mouseX >= effectLeft - 4
                    && mouseX <= Math.max(effectLeft + boxWidth, btnX + 14) + 4
                    && mouseY >= y - 2
                    && mouseY <= y + 32;
                if (nearEffect) {
                    this.murllo$hoveredBeaconEffect = inst.getEffect();
                    this.murllo$renegadeButton.setPosition(btnX, btnY);
                    this.murllo$renegadeButton.visible = true;
                    this.murllo$renegadeButton.active = true;
                    return;
                }
            }
            y += stepY;
        }
        this.murllo$hideRenegadeButton();
    }

    @Unique
    private void murllo$hideRenegadeButton() {
        this.murllo$hoveredBeaconEffect = null;
        if (this.murllo$renegadeButton != null) {
            this.murllo$renegadeButton.visible = false;
            this.murllo$renegadeButton.active = false;
        }
    }
}
