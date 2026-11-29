package com.mna.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.handler.codec.EncoderException;
import java.io.IOException;
import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mna.port.Nbt;

public class ExtendedItemStackPacketBuffer extends FriendlyByteBuf {
    public ExtendedItemStackPacketBuffer(ByteBuf buffer) {
        super(buffer);
    }

    public void writeExtendedItemStack(ItemStack stack) {
        if (stack.isEmpty()) {
            this.writeInt(-1);
        } else {
            this.writeInt(Item.getId(stack.getItem()));
            this.writeInt(stack.getCount());
            CompoundTag nbttagcompound = Nbt.getTag(stack);

            this.writeNbt(nbttagcompound);
        }
    }

    public ItemStack readExtendedItemStack() {
        int itemID = this.readInt();
        if (itemID < 0) {
            return ItemStack.EMPTY;
        }

        int count = this.readInt();
        ItemStack stack = new ItemStack(Item.byId(itemID), count);
        Nbt.setTag(stack, this.readNbt());
        return stack;
    }

    public CompoundTag readNBT() {
        int i = this.readerIndex();
        byte b0 = this.readByte();
        if (b0 == 0) {
            return null;
        }

        this.readerIndex(i);

        try {
            return NbtIo.read(new ByteBufInputStream(this.copy()), net.minecraft.nbt.NbtAccounter.create(2097152L));
        } catch (IOException ioexception) {
            throw new EncoderException(ioexception);
        }
    }

    public void writeNBT(@Nullable CompoundTag nbt) {
        if (nbt == null) {
            this.writeByte(0);
        } else {
            try {
                NbtIo.write(nbt, new ByteBufOutputStream(this));
            } catch (IOException ioexception) {
                throw new EncoderException(ioexception);
            }
        }
    }

    public <T, C extends Collection<T>> C readExtendedCollection(IntFunction<C> p_178372_, Function<ExtendedItemStackPacketBuffer, T> p_178373_) {
        int i = this.readVarInt();
        C c = (C)p_178372_.apply(i);

        for (int j = 0; j < i; j++) {
            c.add(p_178373_.apply(this));
        }

        return c;
    }

    public <T> void writeExtendedCollection(Collection<T> p_178353_, BiConsumer<ExtendedItemStackPacketBuffer, T> p_178354_) {
        this.writeVarInt(p_178353_.size());

        for (T t : p_178353_) {
            p_178354_.accept(this, t);
        }
    }
}
