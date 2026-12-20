package dev.wyseman.harnesssmoke;

import com.kompot.adventurersharness.ability.Overdrive;
import com.kompot.adventurersharness.ability.Powers;
import com.kompot.adventurersharness.config.HarnessConfig;
import com.kompot.adventurersharness.harness.HarnessKinds;
import com.kompot.adventurersharness.harness.WarriorSet;
import com.kompot.adventurersharness.harness.WornHarness;
import com.kompot.adventurersharness.menu.HarnessMenu;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import java.util.UUID;

@Mod("autis_harness_smoke")
public final class HarnessSmoke {
    static final Logger LOG = LogUtils.getLogger();
    static final String[] HARNESSES = {"copper_harness", "diamond_warrior_harness", "greatwood_harness",
            "thaumaturge_harness", "thaumaturge_warrior_harness", "psidust_harness", "psimetal_harness",
            "psi_warrior_harness", "blaze_harness"};
    public HarnessSmoke() { NeoForge.EVENT_BUS.addListener(HarnessSmoke::check); }
    static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError("HARNESS_SMOKE FAIL: " + message);
    }
    static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing " + id);
        return stack;
    }
    private static void check(ServerStartedEvent event) {
        var server = event.getServer();
        var player = FakePlayerFactory.get(server.overworld(), new GameProfile(
                UUID.fromString("cb8b103a-a933-45db-9a2f-a2d0653cc248"), "HarnessFixture"));
        for (String id : HARNESSES) {
            ItemStack stack = item("adventurers_harness_portals:" + id);
            player.setItemSlot(EquipmentSlot.CHEST, stack);
            require(WornHarness.find(player).getItem() == stack.getItem(), "worn lookup " + id);
            HarnessMenu menu = HarnessMenu.forHarness(1, player.getInventory(), stack);
            require(menu.blockRowsShown() == HarnessMenu.blockRows(), "block-row layout " + id);
            require(HarnessKinds.arms(stack) > 0, "arm count " + id);
            for (var slot : menu.slots) {
                if (slot instanceof HarnessMenu.Filtered filtered) {
                    if (id.equals("copper_harness") && filtered.kind() == HarnessMenu.Kind.TOOL)
                        require(!slot.mayPlace(new ItemStack(Items.DIAMOND_PICKAXE)), "copper tool slot disabled");
                    if (id.equals("blaze_harness") && filtered.kind() == HarnessMenu.Kind.RANGED) {
                        require(slot.mayPlace(item("create:potato_cannon")) == slot.isActive(), "Blaze cannon slot follows enabled state");
                        require(!slot.mayPlace(new ItemStack(Items.BOW)), "Blaze cannon slot rejects bow");
                    }
                }
            }
            LOG.info("HARNESS_SMOKE menu PASS {} arms={} rows={}", id, HarnessKinds.arms(stack), menu.blockRowsShown());
        }
        boolean original = HarnessConfig.OVERDRIVE_ENABLED.get();
        try {
            HarnessConfig.OVERDRIVE_ENABLED.set(true);
            boolean multiplayer = server.isDedicatedServer() || server.isPublished();
            require(HarnessConfig.get(HarnessConfig.OVERDRIVE_ENABLED) != multiplayer, "Overdrive effective policy");
            if (multiplayer) {
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack piece = BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                            .filter(stack -> WarriorSet.piece(stack, slot)).findFirst().orElseThrow();
                    player.setItemSlot(slot, piece);
                }
                require(Powers.allowed(player), "full set meets power prerequisites");
                Powers.use(player, 1);
                require(!Overdrive.on(player), "direct server activation rejected despite enabled config");
            }
            LOG.info("HARNESS_SMOKE Overdrive PASS multiplayer={} rawConfig=true effective={}", multiplayer,
                    HarnessConfig.get(HarnessConfig.OVERDRIVE_ENABLED));
        } finally {
            HarnessConfig.OVERDRIVE_ENABLED.set(original);
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        }
        LOG.info("HARNESS_SMOKE SERVER PASS");
    }
}
