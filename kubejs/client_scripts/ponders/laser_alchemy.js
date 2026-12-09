Ponder.tags((event) => {
    /**
     * "kubejs:getting_started" -> the tag name
     * "minecraft:paper"        -> the icon
     * "Getting Started"        -> the title
     * "This is a description"  -> the description
     * [...items]               -> default items
     */
    event.createTag(
        "cabin:ponders",
        "kubejs:gold_machine",
        // Ponder for Kubejs is bugged to not show non kubejs namespace text, edit these in en_us.json instead
        "CABIN",
        "Components which are distinctive to A&B and CABIN",
        ["kubejs:alchemical_laser"]
    );
});

Ponder.registry((event) => {
    // Ponder 1.0.82 moved kinetic helpers onto Create's CreateSceneBuilder. Without
    // this wrapper scene.world has no setKineticSpeed / moveDeployer, and the whole
    // storyboard fails to compile. See #44.
    const CreateSceneBuilder = Java.loadClass("com.simibubi.create.foundation.ponder.CreateSceneBuilder")
    const Pointing = Java.loadClass("net.createmod.catnip.math.Pointing")
    const EntityType = Java.loadClass("net.minecraft.world.entity.EntityType")
    const DeployerBlockEntity = Java.loadClass("com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity")

    event.create("kubejs:alchemical_laser")
        .scene("alchemy_setup", "The Alchemical Laser", "cabin:laser_alchemy", (scene, util) => {
            scene = new CreateSceneBuilder(scene)

            scene.configureBasePlate(0, 0, 5);
            scene.showBasePlate();
            scene.idle(10)

            let largeCog = util.select.position(5, 0, 2)
            let deployerSingle = util.select.position(4, 1, 3)
            let smallCog = util.select.position(4, 1, 2)
            let lamp = util.select.fromTo(4, 1, 4, 4, 2, 4)
            let deployer = util.select.fromTo(4, 1, 2, 4, 2, 4)
            let machine = util.select.position(2, 1, 3)
            let light = util.select.position(2, 1, 2)

            scene.world.showSection(machine, Facing.down)
            scene.idle(15)

            scene.overlay.showText(50)
                .text("Start with a Steel Machine")
                .pointAt(util.vector.topOf(2, 1, 3))
                .colored(PonderPalette.WHITE)
                .placeNearTarget()
            scene.idle(60)

            scene.world.showSection(light, Facing.east)
            scene.overlay.showText(40)
                .text("Attach a Redstone Lamp")
                .pointAt(util.vector.centerOf(2, 1, 2))
                .colored(PonderPalette.WHITE)
                .placeNearTarget()
            scene.idle(60)

            scene.world.setKineticSpeed(deployer, 0)
            scene.world.showSection(deployerSingle, Facing.down)
            scene.idle(15)

            scene.overlay.showText(60)
                .text("Place a Deployer targeting the Invar Machine")
                .pointAt(util.vector.topOf(4, 1, 3))
                .colored(PonderPalette.WHITE)
                .placeNearTarget()
            scene.idle(70)
            scene.overlay.showControls(util.vector.centerOf(4, 1, 3), Pointing.RIGHT, 50)
                .rightClick().withItem(Item.of("create:wrench"))
            scene.idle(8)
            scene.world.modifyBlockEntityNBT(deployerSingle, DeployerBlockEntity, (nbt) => { nbt.Mode = { Mode: "PUNCH" } });

            scene.overlay.showText(50)
                .text("Set it to Punch mode using a Wrench")
                .colored(PonderPalette.GREEN)
                .pointAt(util.vector.topOf(4, 1, 3))
                .placeNearTarget()
            scene.idle(20)
            scene.world.showSection(largeCog, Facing.up)
            scene.world.showSection(smallCog, Facing.down)
            scene.idle(5)
            scene.world.showSection(lamp, Facing.down)
            scene.idle(5)
            scene.world.setKineticSpeed(deployer, 64)
            scene.idle(60)
            scene.overlay.showText(50)
                .attachKeyFrame()
                .text("Whenever the Deployer activates...")
                .pointAt(util.vector.topOf(4, 1, 3))
                .colored(PonderPalette.WHITE)
                .placeNearTarget()

            scene.idle(30)
            scene.world.toggleRedstonePower(lamp)
            scene.idle(3)
            scene.world.moveDeployer(util.grid.at(4, 1, 3), 1, 25);
            scene.idle(15)
            scene.idle(10)

            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 2), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 1), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 0), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, -1), 0xFF9600, 10)

            scene.idle(3)
            scene.world.moveDeployer(util.grid.at(4, 1, 3), -1, 25);
            scene.idle(10)
            scene.world.toggleRedstonePower(lamp)

            scene.overlay.showText(50)
                .text("...the Laser Lamp will emit a High-Energy Beam")
                .colored(PonderPalette.GREEN)
                .pointAt(util.vector.centerOf(2, 1, 2))
                .placeNearTarget()
            scene.idle(60)

            scene.world.showSection(util.select.fromTo(1, 1, 0, 3, 1, 0), Facing.west)
            scene.idle(5)
            scene.world.createEntity((level) => {
                let cart = EntityType.HOPPER_MINECART.create(level)
                cart.setPos(2.5, 1.0, 0.0)
                return cart
            })
            scene.idle(20)
            scene.overlay.showText(80)
                .attachKeyFrame()
                .text("Hopper Minecarts caught in the Beam will process their contained Items")
                .pointAt(util.vector.centerOf(2, 1, 0))
                .colored(PonderPalette.WHITE)
                .placeNearTarget()
            scene.idle(70)

            scene.overlay.showControls(util.vector.centerOf(2, 1, 0), Pointing.DOWN, 40)
                .withItem(Item.of("minecraft:hopper_minecart"))
            scene.idle(5)
            scene.overlay.showControls(util.vector.centerOf(2, 1, 0), Pointing.UP, 35)
                .withItem(Item.of("minecraft:basalt"))
            scene.idle(30)

            scene.world.toggleRedstonePower(lamp)
            scene.idle(3)
            scene.world.moveDeployer(util.grid.at(4, 1, 3), 1, 25);
            scene.idle(15)
            scene.idle(10)

            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 2), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 1), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, 0), 0xFF9600, 10)
            scene.effects.createRedstoneParticles(util.grid.at(2, 1, -1), 0xFF9600, 10)

            scene.idle(3)
            scene.world.moveDeployer(util.grid.at(4, 1, 3), -1, 25);
            scene.idle(10)

            scene.overlay.showControls(util.vector.centerOf(2, 1, 0), Pointing.DOWN, 40)
                .withItem(Item.of("minecraft:hopper_minecart"))
            scene.idle(5)
            scene.overlay.showControls(util.vector.centerOf(2, 1, 0), Pointing.UP, 35)
                .withItem(Item.of("minecraft:redstone"))

            scene.world.toggleRedstonePower(lamp)
        })
})
