package dev.wyseman.harnesssmoke;

import com.kompot.adventurersharness.ability.HarnessServer;
import com.kompot.adventurersharness.client.HarnessScreen;
import com.kompot.adventurersharness.config.HarnessConfig;
import com.kompot.adventurersharness.harness.HarnessData;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Test-only, opt-in by installing the fixture jar in an isolated single-player instance. */
@EventBusSubscriber(modid = "autis_harness_smoke", value = Dist.CLIENT)
public final class HarnessClientSmoke {
    private static int ticks;
    private static boolean done;
    private static final double[] SCALES = {1.0, 0.5, 2.0};

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (done || mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (ticks++ < 60) return;
        if (ticks == 61) checkPowerMenu();
        int elapsed = ticks - 61;
        int test = elapsed / 100;
        int phase = elapsed % 100;
        if (test >= HarnessSmoke.HARNESSES.length * SCALES.length) {
            HarnessSmoke.require(HarnessConfig.get(HarnessConfig.OVERDRIVE_ENABLED), "private single-player Overdrive remains available");
            HarnessSmoke.LOG.info("HARNESS_SMOKE CLIENT PASS: 27 harness/scale cases, first/third person and menus");
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                boolean config = HarnessConfig.OVERDRIVE_ENABLED.get();
                try {
                    // Exercise the real LAN-state predicate without publishing a test server on the LAN.
                    var published = server.getClass().getDeclaredField("publishedPort");
                    published.setAccessible(true);
                    int originalPort = published.getInt(server);
                    try {
                        HarnessConfig.OVERDRIVE_ENABLED.set(true);
                        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                            ItemStack piece = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                                    .filter(stack -> com.kompot.adventurersharness.harness.WarriorSet.piece(stack, slot)).findFirst().orElseThrow();
                            player.setItemSlot(slot, piece);
                        }
                        com.kompot.adventurersharness.ability.Powers.use(player, 1);
                        HarnessSmoke.require(com.kompot.adventurersharness.ability.Overdrive.on(player), "private SP activation allowed");
                        published.setInt(server, 25598);
                        HarnessSmoke.require(server.isPublished(), "LAN predicate set");
                        com.kompot.adventurersharness.ability.Powers.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
                        HarnessSmoke.require(!com.kompot.adventurersharness.ability.Overdrive.on(player), "LAN transition clears active Overdrive");
                        com.kompot.adventurersharness.ability.Powers.use(player, 1);
                        HarnessSmoke.require(!com.kompot.adventurersharness.ability.Overdrive.on(player), "LAN activation rejected");
                        HarnessSmoke.LOG.info("HARNESS_SMOKE LAN STATE PASS: private activation allowed, LAN clears and rejects Overdrive");
                    } finally { published.setInt(server, originalPort); }
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError("LAN state fixture failed", e);
                } finally { HarnessConfig.OVERDRIVE_ENABLED.set(config); }
            });
            done = true;
            return;
        }
        String id = HarnessSmoke.HARNESSES[test % HarnessSmoke.HARNESSES.length];
        double scale = SCALES[test / HarnessSmoke.HARNESSES.length];
        var uuid = mc.player.getUUID();
        if (phase == 0) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                HarnessSmoke.require(player != null, "test player exists");
                player.setGameMode(GameType.CREATIVE);
                player.getAttribute(Attributes.SCALE).setBaseValue(scale);
                ItemStack harness = HarnessSmoke.item("adventurers_harness_portals:" + id);
                HarnessData.setFuel(harness, new ItemStack[]{new ItemStack(Items.COAL, 64), ItemStack.EMPTY, ItemStack.EMPTY});
                if (id.equals("blaze_harness")) {
                    HarnessData.setRangedWeapon(harness, 0, HarnessSmoke.item("create:potato_cannon"));
                }
                player.setItemSlot(EquipmentSlot.CHEST, harness);
                player.setYRot(0);
                player.setXRot(0);
            });
        }
        if (phase == 25 && scale == 1.0) {
            Screenshot.grab(mc.gameDirectory, "harness-" + id + ".png", mc.getMainRenderTarget(), message -> {});
        }
        if (phase == 30) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (phase == 55) server.execute(() -> HarnessServer.openInventory(server.getPlayerList().getPlayer(uuid)));
        if (phase == 80) {
            HarnessSmoke.require(mc.screen instanceof HarnessScreen, "screen opens for " + id);
            mc.player.closeContainer();
            HarnessSmoke.LOG.info("HARNESS_SMOKE render/menu PASS {} scale={}", id, scale);
        }
    }
    private static void checkPowerMenu() {
        boolean original = HarnessConfig.OVERDRIVE_ENABLED.get();
        try {
            var screen = new com.kompot.adventurersharness.client.RadialMenuScreen();
            var type = screen.getClass();
            var nodes = type.getDeclaredField("nodes");
            var plate = type.getDeclaredField("modeFanPlate");
            var count = type.getDeclaredMethod("modeCount");
            var label = type.getDeclaredMethod("modeLabel", int.class);
            nodes.setAccessible(true);
            plate.setAccessible(true);
            count.setAccessible(true);
            label.setAccessible(true);
            nodes.set(screen, new int[]{6});
            plate.setInt(screen, 0);
            HarnessConfig.OVERDRIVE_ENABLED.set(false);
            HarnessSmoke.require((int) count.invoke(screen) == 1, "disabled Overdrive hidden from power menu");
            var text = (net.minecraft.network.chat.Component) label.invoke(screen, 0);
            HarnessSmoke.require(text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translated
                    && translated.getKey().equals("radial.adventurers_harness.stimulants"), "Inject Stimulants remains available");
            HarnessConfig.OVERDRIVE_ENABLED.set(true);
            HarnessSmoke.require((int) count.invoke(screen) == 2, "private SP retains both powers");
            HarnessSmoke.LOG.info("HARNESS_SMOKE RADIAL PASS: disabled Overdrive hidden, Inject Stimulants retained");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Power menu fixture failed", e);
        } finally { HarnessConfig.OVERDRIVE_ENABLED.set(original); }
    }

}
