package dev.wyseman.ipsablecompat;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.FogRendererContext;
import qouteall.imm_ptl.core.render.context_management.StaticFieldsSwappingManager;
import dev.wyseman.ipsablecompat.mixin.EarlyFogTeleportMixin;
import dev.wyseman.ipsablecompat.mixin.FogSwapAccessor;

public final class FogTeleportTest {
    // Standalone execution has no mixin transformer; emulate only the field accessor.
    static final class Manager extends StaticFieldsSwappingManager<FogRendererContext> implements FogSwapAccessor {
        Manager(){super(c->{},c->{},false,FogRendererContext::new);}
        @SuppressWarnings("unchecked") public ResourceKey<Level> ipsablecompat$getOuterDimension(){
            try {var field=StaticFieldsSwappingManager.class.getDeclaredField("outerDimension");field.setAccessible(true);return (ResourceKey<Level>)field.get(this);}
            catch(ReflectiveOperationException e){throw new AssertionError(e);}
        }
    }
    public static void main(String[] args) throws Exception {
        FogRendererContext.swappingManager = new Manager();
        boolean failed=false;
        try { FogRendererContext.onPlayerTeleport(Level.OVERWORLD,Level.NETHER); }
        catch (NullPointerException expected) { failed=true; }
        if(!failed)throw new AssertionError("Original early teleport must reproduce the null-context failure");
        var hook=EarlyFogTeleportMixin.class.getDeclaredMethod("ipsablecompat$initializeSource",ResourceKey.class,ResourceKey.class,CallbackInfo.class);hook.setAccessible(true);
        hook.invoke(null,Level.OVERWORLD,Level.NETHER,new CallbackInfo("onPlayerTeleport",false));
        FogRendererContext.onPlayerTeleport(Level.OVERWORLD,Level.NETHER);
        if(FogRendererContext.swappingManager.getCurrentDimension()!=Level.NETHER)throw new AssertionError("destination context");
        hook.invoke(null,Level.NETHER,Level.OVERWORLD,new CallbackInfo("onPlayerTeleport",false));
        if(FogRendererContext.swappingManager.getCurrentDimension()!=Level.NETHER)throw new AssertionError("existing context altered");
        FogRendererContext.onPlayerTeleport(Level.NETHER,Level.OVERWORLD);
        if(FogRendererContext.swappingManager.getCurrentDimension()!=Level.OVERWORLD)throw new AssertionError("return context");
        System.out.println("FOG_TELEPORT PASS: original failure reproduced; early and ordinary round-trip context transitions; Java "+System.getProperty("java.version"));
    }
}
