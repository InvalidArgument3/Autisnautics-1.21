package com.mna.items.sorcery;

import com.mna.items.renderers.ItemSpellRenderer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import com.mna.port.NonNullLazy;

public class Bangle extends MagicStaff {
    public Bangle(float attackDamage) {
        super(attackDamage);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(
            new IClientItemExtensions() {
                private final NonNullLazy<BlockEntityWithoutLevelRenderer> ister = NonNullLazy.of(
                    () -> new ItemSpellRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels())
                );

                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    return this.ister.get();
                }
            }
        );
    }
}
