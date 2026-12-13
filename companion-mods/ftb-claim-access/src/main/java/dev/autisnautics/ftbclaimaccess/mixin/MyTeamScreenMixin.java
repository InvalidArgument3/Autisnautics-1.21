package dev.autisnautics.ftbclaimaccess.mixin;

import dev.autisnautics.ftbclaimaccess.ClaimAccessButton;
import dev.ftb.mods.ftblibrary.ui.BaseScreen;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.TextBox;
import dev.ftb.mods.ftbteams.client.gui.MyTeamScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MyTeamScreen.class, remap = false)
abstract class MyTeamScreenMixin extends BaseScreen {
    @Shadow private Panel memberPanel;
    @Shadow private Panel chatPanel;
    @Shadow private TextBox chatBox;

    @Unique private ClaimAccessButton ftbClaimAccess$button;

    @Inject(method = "addWidgets", at = @At("RETURN"))
    private void ftbClaimAccess$addButton(CallbackInfo ci) {
        ftbClaimAccess$button = new ClaimAccessButton(this);
        add(ftbClaimAccess$button);
    }

    @Inject(method = "alignWidgets", at = @At("RETURN"))
    private void ftbClaimAccess$alignButton(CallbackInfo ci) {
        int footerHeight = 22;
        // The member panel lays out the chat during FTB's widget refresh.
        // Reserve the footer after that layout has finished.
        memberPanel.setHeight(getHeight() - 23 - footerHeight);
        chatPanel.setHeight(getHeight() - 40 - footerHeight);
        chatPanel.movePanelScroll(0, chatPanel.getContentHeight());
        chatBox.setY(getHeight() - 15 - footerHeight);
        ftbClaimAccess$button.setPosAndSize(3, getHeight() - footerHeight, getWidth() - 6, 19);
    }
}
