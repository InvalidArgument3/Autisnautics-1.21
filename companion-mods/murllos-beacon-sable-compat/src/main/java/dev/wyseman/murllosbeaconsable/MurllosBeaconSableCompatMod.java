package dev.wyseman.murllosbeaconsable;

import com.murllo.beacon.api.BeaconHooks;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

@Mod(MurllosBeaconSableCompatMod.MOD_ID)
public final class MurllosBeaconSableCompatMod {
    public static final String MOD_ID = "murllos_beacon_sable_compat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Set<UUID> PERMANENTLY_REMOVED_GRIDS = ConcurrentHashMap.newKeySet();
    private static final Set<SubLevelContainer> OBSERVED_CONTAINERS =
        Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public MurllosBeaconSableCompatMod(IEventBus modEventBus) {
        BeaconHooks.registerAdapter(new SableBeaconAdapter());
        NeoForge.EVENT_BUS.addListener(MurllosBeaconSableCompatMod::onLevelLoad);
        LOGGER.info("Registered Sable grid adapter for Murllo's Beacon");
    }

    static boolean wasPermanentlyRemoved(UUID gridId) {
        return PERMANENTLY_REMOVED_GRIDS.contains(gridId);
    }

    private static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        SubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
        if (container == null || !OBSERVED_CONTAINERS.add(container)) {
            return;
        }
        container.addObserver(new SubLevelObserver() {
            @Override
            public void onSubLevelAdded(SubLevel subLevel) {
                if (subLevel != null && subLevel.getUniqueId() != null) {
                    PERMANENTLY_REMOVED_GRIDS.remove(subLevel.getUniqueId());
                }
            }

            @Override
            public void onSubLevelRemoved(SubLevel subLevel, SubLevelRemovalReason reason) {
                if (subLevel == null || subLevel.getUniqueId() == null) {
                    return;
                }
                if (reason == SubLevelRemovalReason.REMOVED) {
                    if (PERMANENTLY_REMOVED_GRIDS.size() > 2048) {
                        PERMANENTLY_REMOVED_GRIDS.clear();
                    }
                    PERMANENTLY_REMOVED_GRIDS.add(subLevel.getUniqueId());
                } else if (reason == SubLevelRemovalReason.UNLOADED) {
                    // Snapshot exact final world coordinates & tilt right before Sable unloads the ship.
                    SableBeaconAdapter.withUnloadingSubLevel(subLevel, () ->
                        BeaconHooks.notifyGridUnloading(serverLevel, subLevel.getUniqueId().toString())
                    );
                }
            }
        });
    }
}
