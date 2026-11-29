package com.mna.network.messages.to_server;

import com.mna.ManaAndArtifice;
import com.mna.Registries;
import com.mna.api.spells.base.ISpellComponent;
import com.mna.blocks.tileentities.wizard_lab.ISelectSpellComponents;
import com.mna.network.messages.BaseServerMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class WizardLabSelectSpellComponentMessage extends BaseServerMessage {
    private ResourceLocation spellComponent;

    public WizardLabSelectSpellComponentMessage() {
        this.messageIsValid = false;
    }

    public WizardLabSelectSpellComponentMessage(ResourceLocation spellComponent) {
        this.spellComponent = spellComponent;
        this.messageIsValid = true;
    }

    public final ResourceLocation getSpellComponent() {
        return this.spellComponent;
    }

    public static final WizardLabSelectSpellComponentMessage decode(FriendlyByteBuf buf) {
        WizardLabSelectSpellComponentMessage msg = new WizardLabSelectSpellComponentMessage();

        try {
            msg.spellComponent = buf.readResourceLocation();
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            ManaAndArtifice.LOGGER.error("Exception while reading WizardLabSelectSpellComponentMessage: " + e);
            return msg;
        }

        msg.messageIsValid = true;
        return msg;
    }

    public static final void encode(WizardLabSelectSpellComponentMessage msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.spellComponent);
    }

    @Override
    public void Handle(ServerLevel world, ServerPlayer player) {
        if (player.containerMenu != null && player.containerMenu instanceof ISelectSpellComponents componentMenu) {
            ResourceLocation comp = this.getSpellComponent();
            ISpellComponent resolved = null;
            if (Registries.Shape.get().containsKey(comp)) {
                resolved = Registries.Shape.get().getValue(comp);
            } else if (Registries.Modifier.get().containsKey(comp)) {
                resolved = Registries.Modifier.get().getValue(comp);
            } else if (Registries.SpellEffect.get().containsKey(comp)) {
                resolved = Registries.SpellEffect.get().getValue(comp);
            }

            if (resolved != null) {
                componentMenu.setSpellComponent(resolved);
            }
        }
    }
}
