package com.ebicep.chatplus.neoforge


import com.ebicep.chatplus.MOD_ID
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLEnvironment


@Mod(MOD_ID)
object ChatPlusForge {

    init {
        // ChatPlus is client-only. On a dedicated server this must be a harmless no-op so no
        // client classes (com.mojang.blaze3d..., InputConstants, screens) are loaded.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ChatPlusPlatformInitImpl.platformInit()
        }
    }

}
