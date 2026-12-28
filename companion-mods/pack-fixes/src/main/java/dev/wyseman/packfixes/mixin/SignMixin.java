package dev.wyseman.packfixes.mixin;

import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.mehvahdjukaar.amendments.events.behaviors.HangingSignDisplayItem", remap=false)
abstract class SignMixin {
    @Inject(method="setMessagesAndUpdate", at=@At("HEAD"), cancellable=true)
    private static void remember(SignBlockEntity sign, boolean front, String marker, CallbackInfo ci) {
        var data = sign.getPersistentData();
        String key = front ? "packfixes:front" : "packfixes:back";
        var ops = sign.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        if (!marker.isEmpty()) {
            SignText.DIRECT_CODEC.encodeStart(ops, sign.getText(front)).result()
                .ifPresent(tag -> data.put(key, tag));
        } else if (data.contains(key)) {
            var saved = SignText.DIRECT_CODEC.parse(ops, data.get(key)).result();
            if (saved.isPresent()) {
                data.remove(key);
                sign.setText(saved.get(), front);
                ci.cancel();
            }
        }
    }
}
