package dev.autisnautics.ftbclaimaccess;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.SimpleTextButton;
import dev.ftb.mods.ftblibrary.ui.WidgetType;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import xaero.pac.OpenPartiesAndClaims;
import xaero.pac.client.api.OpenPACClientAPI;
import xaero.pac.client.player.config.PlayerConfigClientStorage;
import xaero.pac.client.world.capability.api.ClientWorldCapabilityTypes;
import xaero.pac.common.packet.config.PlayerConfigOptionValuePacket;
import xaero.pac.common.packet.config.ServerboundPlayerConfigOptionValuePacket;
import xaero.pac.common.server.player.config.PlayerConfigOptionSpec;
import xaero.pac.common.server.player.config.api.PlayerConfigType;
import xaero.pac.common.server.player.config.api.v2.PlayerConfigOptions;

import java.util.List;

import static xaero.pac.common.player.config.PlayerConfigConstants.ALLIES_EXCEPTION_ID;
import static xaero.pac.common.player.config.PlayerConfigConstants.PARTY_EXCEPTION_ID;

public final class ClaimAccessButton extends SimpleTextButton {
    private static final String LABEL = "ftb_claim_access.allow_allies";
    private ClaimAccessState state = new ClaimAccessState(null, false);
    private String reason = ".unavailable";

    public ClaimAccessButton(Panel parent) {
        super(parent, Component.translatable(LABEL), Icon.empty());
        refresh();
    }

    @Override
    public void tick() {
        refresh();
    }

    @Override
    public boolean renderTitleInCenter() {
        return true;
    }

    @Override
    public Component getTitle() {
        String status = switch (state.value()) {
            case PARTY_EXCEPTION_ID -> ".party";
            case ALLIES_EXCEPTION_ID -> ".allies";
            case null -> reason;
            default -> ".custom";
        };
        Component value = Component.translatable(LABEL + status);
        if (".locked".equals(reason) || ".shared".equals(reason)) {
            value = Component.translatable(LABEL + ".locked", value);
        }
        return Component.translatable(LABEL + ".status", value);
    }

    @Override
    public WidgetType getWidgetType() {
        return state.nextValue() == null ? WidgetType.DISABLED : super.getWidgetType();
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        list.add(getTitle());
        list.add(Component.translatable(LABEL + ".access"));
        list.add(Component.translatable(LABEL + ".actions"));
        list.add(Component.translatable(LABEL + ".scope"));
        if (reason != null) {
            list.add(Component.translatable(LABEL + reason + ".help"));
        } else if (state.nextValue() == null) {
            list.add(Component.translatable(LABEL + ".custom.help"));
        }
    }

    @Override
    public void onClicked(MouseButton button) {
        if (!button.isLeft()) {
            return;
        }

        PlayerConfigClientStorage config = refresh();
        String next = state.nextValue();
        if (config == null || next == null) {
            return;
        }
        var option = config.getOption(PlayerConfigOptions.FULL_ACCESS);
        if (!option.getValidator().test(config, next)) {
            return;
        }

        // Use the same packet and encoder as OPAC's own PlayerConfigClientSynchronizer.
        // PLAYER with no owner or sub-ID targets the sender's main player config.
        var entry = PlayerConfigOptionValuePacket.Entry.of((PlayerConfigOptionSpec<String>) option.getOption(), next);
        OpenPartiesAndClaims.INSTANCE.getPacketHandler().sendToServer(
                new ServerboundPlayerConfigOptionValuePacket(PlayerConfigType.PLAYER, null, null, List.of(entry)));
        // OPAC echoes the authoritative value. Leave its client storage untouched here.
        playClickSound();
    }

    private PlayerConfigClientStorage refresh() {
        state = new ClaimAccessState(null, false);
        reason = ".unavailable";
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return null;
        }
        var api = OpenPACClientAPI.get();
        var world = api.getCapabilityHelper().getCapability(minecraft.level, ClientWorldCapabilityTypes.MAIN_CAP);
        if (world == null || !world.getClientWorldData().serverHasMod()
                || !world.getClientWorldData().serverHasClaimsEnabled()) {
            return null;
        }

        var manager = api.getPlayerConfigClientStorageManager();
        if (!(manager.getMyPlayerConfig() instanceof PlayerConfigClientStorage config)
                || config.getType() != PlayerConfigType.PLAYER || config.getSubId() != null
                || (config.getOwner() != null && !config.getOwner().equals(minecraft.player.getUUID()))) {
            return null;
        }
        if (config.isSyncInProgress()) {
            reason = ".syncing";
            return null;
        }
        if (!config.getPermissions().canView() || config.isBeingDeleted()) {
            return null;
        }

        var option = config.getOption(PlayerConfigOptions.FULL_ACCESS);
        String value = option.isDefaulted()
                ? manager.getDefaultPlayerConfig().getOption(PlayerConfigOptions.FULL_ACCESS).getValue()
                : option.getValue();
        if (value == null) {
            return null;
        }
        var claims = OpenPartiesAndClaims.INSTANCE.getClientDataInternal().getClaimsManager();
        boolean shared = claims.usingPartyOwnedClaims()
                && minecraft.player.getUUID().equals(claims.getCurrentPartyOwner());
        boolean editable = !shared && config.getPermissions().canEdit() && option.isMutable()
                && option.isSyncable() && option.isDirectlyConfigurable();
        reason = shared ? ".shared" : editable ? null : ".locked";
        state = new ClaimAccessState(value, editable);
        return config;
    }
}
