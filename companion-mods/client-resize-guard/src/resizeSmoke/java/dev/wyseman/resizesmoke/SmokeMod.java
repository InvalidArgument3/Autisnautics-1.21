package dev.wyseman.resizesmoke;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
@Mod("autis_resize_smoke")
public final class SmokeMod {
    public SmokeMod() {
        if (Boolean.getBoolean("autis.pocketSmoke")) NeoForge.EVENT_BUS.register(PocketSmoke.class);
        if (Boolean.getBoolean("autis.shrinkSmoke")) NeoForge.EVENT_BUS.register(ShrinkSmoke.class);
        else if (Boolean.getBoolean("autis.jointSmoke")) NeoForge.EVENT_BUS.register(JointSmoke.class);
        else if (Boolean.getBoolean("autis.mechanicsSmoke")) NeoForge.EVENT_BUS.register(MechanicsSmoke.class);
        else if (Boolean.getBoolean("autis.renderSmoke")) NeoForge.EVENT_BUS.register(RenderSceneSmoke.class);
        else if (Boolean.getBoolean("autis.lifecycleSmoke")) { NeoForge.EVENT_BUS.register(LifecycleSmoke.class); NeoForge.EVENT_BUS.register(SableSmoke.class); }
        else { NeoForge.EVENT_BUS.register(SableSmoke.class); NeoForge.EVENT_BUS.register(WalkerSmoke.class); }
    }
}
