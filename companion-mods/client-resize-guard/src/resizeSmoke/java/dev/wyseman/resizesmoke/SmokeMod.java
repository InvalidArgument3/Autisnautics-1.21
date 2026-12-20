package dev.wyseman.resizesmoke;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
@Mod("autis_resize_smoke")
public final class SmokeMod {
    public SmokeMod() { NeoForge.EVENT_BUS.register(SableSmoke.class); NeoForge.EVENT_BUS.register(WalkerSmoke.class); }
}
