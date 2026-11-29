package com.mna.gui.block;

import com.mna.gui.base.GuiJEIDisable;
import com.mna.gui.containers.particle.ParticleEmissionContainer;
import com.mna.gui.widgets.MASliderNotifiable;
import com.mna.particles.emitter.EmitterData;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.event.ScreenEvent.BackgroundRendered;
import net.neoforged.neoforge.common.NeoForge;

public class GuiParticleEmission extends GuiJEIDisable<ParticleEmissionContainer> {
    private Button enableButton;

    public GuiParticleEmission(ParticleEmissionContainer container, Inventory playerInventory, Component title) {
        super(container, playerInventory, title);
    }

    protected void init() {
        super.init();
        if (((ParticleEmissionContainer)this.menu).isForPlayer() && this.minecraft.options.getCameraType() == CameraType.FIRST_PERSON) {
            this.minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }

        int yPos = 10;
        int spacing = 12;
        int buttonWidth = 120;
        Minecraft mc = Minecraft.getInstance();
        this.enableButton = Button.builder(
                Component.literal("Enabled: " + (((ParticleEmissionContainer)this.menu).getData().enabled ? "Yes" : "No")), b -> {
                    ((ParticleEmissionContainer)this.menu).getData().enabled = !((ParticleEmissionContainer)this.menu).getData().enabled;
                    ((ParticleEmissionContainer)this.menu).update(false);
                    b.setMessage(Component.literal("Enabled: " + (((ParticleEmissionContainer)this.menu).getData().enabled ? "Yes" : "No")));
                    this.setControlsEnabled(((ParticleEmissionContainer)this.menu).getData().enabled);
                }
            )
            .pos(mc.screen.width / 2 - buttonWidth / 2, 5)
            .size(buttonWidth, 20)
            .build();
        this.addRenderableWidget(this.enableButton);
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Amount: "),
                Component.literal(""),
                1.0,
                20.0,
                ((ParticleEmissionContainer)this.menu).getData().amount,
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().amount = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Rate: "),
                Component.literal(""),
                1.0,
                40.0,
                ((ParticleEmissionContainer)this.menu).getData().rate,
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().rate = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Red: "),
                Component.literal(""),
                -1.0,
                255.0,
                ((ParticleEmissionContainer)this.menu).getData().rgbStart[0],
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().rgbStart[0] = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Green: "),
                Component.literal(""),
                -1.0,
                255.0,
                ((ParticleEmissionContainer)this.menu).getData().rgbStart[1],
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().rgbStart[1] = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Blue: "),
                Component.literal(""),
                -1.0,
                255.0,
                ((ParticleEmissionContainer)this.menu).getData().rgbStart[2],
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().rgbStart[2] = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Alpha: "),
                Component.literal(""),
                30.0,
                255.0,
                ((ParticleEmissionContainer)this.menu).getData().rgbStart[3],
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().rgbStart[3] = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Vel X: "),
                Component.literal(""),
                -1.0,
                1.0,
                ((ParticleEmissionContainer)this.menu).getData().velocity[0],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().velocity[0] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Vel Y: "),
                Component.literal(""),
                -1.0,
                1.0,
                ((ParticleEmissionContainer)this.menu).getData().velocity[1],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().velocity[1] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Vel Z: "),
                Component.literal(""),
                -1.0,
                1.0,
                ((ParticleEmissionContainer)this.menu).getData().velocity[2],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().velocity[2] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Offset X: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().offset[0],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().offset[0] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Offset Y: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().offset[1],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().offset[1] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Offset Z: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().offset[2],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().offset[2] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("X Spread: "),
                Component.literal(""),
                0.0,
                2.0,
                ((ParticleEmissionContainer)this.menu).getData().spread[0],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().spread[0] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Y Spread: "),
                Component.literal(""),
                0.0,
                2.0,
                ((ParticleEmissionContainer)this.menu).getData().spread[1],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().spread[1] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Z Spread: "),
                Component.literal(""),
                0.0,
                2.0,
                ((ParticleEmissionContainer)this.menu).getData().spread[2],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().spread[2] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Target X: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().target[0],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().target[0] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Target Y: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().target[1],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().target[1] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Target Z: "),
                Component.literal(""),
                -8.0,
                8.0,
                ((ParticleEmissionContainer)this.menu).getData().target[2],
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().target[2] = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing * 2;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Scale: "),
                Component.literal(""),
                0.25,
                10.0,
                ((ParticleEmissionContainer)this.menu).getData().scale * 25.0F,
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().scale = (float)s.getValue() / 25.0F;
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Gravity: "),
                Component.literal(""),
                0.0,
                1.0,
                ((ParticleEmissionContainer)this.menu).getData().gravity,
                0.0,
                4,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().gravity = (float)s.getValue();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        this.addRenderableWidget(
            new MASliderNotifiable(
                10,
                yPos,
                120,
                10,
                Component.literal("Max Age: "),
                Component.literal(""),
                0.0,
                60.0,
                ((ParticleEmissionContainer)this.menu).getData().age,
                1.0,
                0,
                true,
                s -> {
                    ((ParticleEmissionContainer)this.menu).getData().age = s.getValueInt();
                    ((ParticleEmissionContainer)this.menu).update(false);
                }
            )
        );
        yPos += spacing;
        int var26 = 10;
        int var35 = 22;
        this.addRenderableWidget(Button.builder(Component.literal("Type: " + ((ParticleEmissionContainer)this.menu).getData().type.name()), b -> {
            int ordinal = (((ParticleEmissionContainer)this.menu).getData().type.ordinal() + 1) % EmitterData.ParticleTypes.values().length;
            ((ParticleEmissionContainer)this.menu).getData().type = EmitterData.ParticleTypes.values()[ordinal];
            ((ParticleEmissionContainer)this.menu).update(false);
            b.setMessage(Component.literal("Type: " + ((ParticleEmissionContainer)this.menu).getData().type.name()));
        }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build());
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(Component.literal("Random Color: " + (((ParticleEmissionContainer)this.menu).getData().randomColor ? "Yes" : "No")), b -> {
                ((ParticleEmissionContainer)this.menu).getData().randomColor = !((ParticleEmissionContainer)this.menu).getData().randomColor;
                ((ParticleEmissionContainer)this.menu).update(false);
                b.setMessage(Component.literal("Random Color: " + (((ParticleEmissionContainer)this.menu).getData().randomColor ? "Yes" : "No")));
            }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build()
        );
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(Component.literal("Random Scale: " + (((ParticleEmissionContainer)this.menu).getData().randomScale ? "Yes" : "No")), b -> {
                ((ParticleEmissionContainer)this.menu).getData().randomScale = !((ParticleEmissionContainer)this.menu).getData().randomScale;
                ((ParticleEmissionContainer)this.menu).update(false);
                b.setMessage(Component.literal("Random Scale: " + (((ParticleEmissionContainer)this.menu).getData().randomScale ? "Yes" : "No")));
            }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build()
        );
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(
                    Component.literal("Random Target: " + (((ParticleEmissionContainer)this.menu).getData().randomTarget ? "Yes" : "No")), b -> {
                        ((ParticleEmissionContainer)this.menu).getData().randomTarget = !((ParticleEmissionContainer)this.menu).getData().randomTarget;
                        ((ParticleEmissionContainer)this.menu).update(false);
                        b.setMessage(Component.literal("Random Target: " + (((ParticleEmissionContainer)this.menu).getData().randomTarget ? "Yes" : "No")));
                    }
                )
                .pos(mc.screen.width - 10 - buttonWidth, var26)
                .size(buttonWidth, 20)
                .build()
        );
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(Component.literal("Random Speed: " + (((ParticleEmissionContainer)this.menu).getData().randomSpeed ? "Yes" : "No")), b -> {
                ((ParticleEmissionContainer)this.menu).getData().randomSpeed = !((ParticleEmissionContainer)this.menu).getData().randomSpeed;
                ((ParticleEmissionContainer)this.menu).update(false);
                b.setMessage(Component.literal("Random Speed: " + (((ParticleEmissionContainer)this.menu).getData().randomSpeed ? "Yes" : "No")));
            }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build()
        );
        var26 += var35;
        this.addRenderableWidget(Button.builder(Component.literal("Mirror: " + (((ParticleEmissionContainer)this.menu).getData().mirror ? "Yes" : "No")), b -> {
            ((ParticleEmissionContainer)this.menu).getData().mirror = !((ParticleEmissionContainer)this.menu).getData().mirror;
            ((ParticleEmissionContainer)this.menu).update(false);
            b.setMessage(Component.literal("Mirror: " + (((ParticleEmissionContainer)this.menu).getData().mirror ? "Yes" : "No")));
        }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build());
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(Component.literal("Collision: " + (((ParticleEmissionContainer)this.menu).getData().collision ? "Yes" : "No")), b -> {
                ((ParticleEmissionContainer)this.menu).getData().collision = !((ParticleEmissionContainer)this.menu).getData().collision;
                ((ParticleEmissionContainer)this.menu).update(false);
                b.setMessage(Component.literal("Collision: " + (((ParticleEmissionContainer)this.menu).getData().collision ? "Yes" : "No")));
            }).pos(mc.screen.width - 10 - buttonWidth, var26).size(buttonWidth, 20).build()
        );
        var26 += var35;
        this.addRenderableWidget(
            Button.builder(
                    Component.literal("Show in First Person: " + (((ParticleEmissionContainer)this.menu).getData().showInFirstPerson ? "Yes" : "No")),
                    b -> {
                        ((ParticleEmissionContainer)this.menu).getData().showInFirstPerson = !((ParticleEmissionContainer)this.menu).getData().showInFirstPerson;
                        ((ParticleEmissionContainer)this.menu).update(false);
                        b.setMessage(
                            Component.literal(
                                "Show in First Person: " + (((ParticleEmissionContainer)this.menu).getData().showInFirstPerson ? "Yes" : "No")
                            )
                        );
                    }
                )
                .pos(mc.screen.width - 10 - buttonWidth, var26)
                .size(buttonWidth, 20)
                .build()
        );
        var26 += var35;
        this.setControlsEnabled(((ParticleEmissionContainer)this.menu).getData().enabled);
    }

    public boolean mouseDragged(double pMouseX, double pMouseY, int pButton, double pDragX, double pDragY) {
        return this.getFocused() != null && this.isDragging() && pButton == 0 ? this.getFocused().mouseDragged(pMouseX, pMouseY, pButton, pDragX, pDragY) : false;
    }

    public void setControlsEnabled(boolean enabled) {
        this.children().forEach(c -> {
            if (c instanceof Button) {
                ((Button)c).active = enabled;
                ((Button)c).visible = enabled;
            }
        });
        this.enableButton.active = true;
        this.enableButton.visible = true;
    }

    protected void renderBg(GuiGraphics pGuiGraphics, float partialTick, int mouseX, int mouseY) {
        NeoForge.EVENT_BUS.post(new BackgroundRendered(this, pGuiGraphics));
    }

    protected void renderLabels(GuiGraphics pGuiGraphics, int p_97809_, int p_97810_) {
    }

    public void onClose() {
        super.onClose();
        ((ParticleEmissionContainer)this.menu).update(true);
    }
}
