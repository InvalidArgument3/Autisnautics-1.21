package net.autisnautics.shipclaims;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
public class Test {
    public static void main(String[] args) {
        var f=new ShipClaims.Fleet();
        UUID id=UUID.randomUUID(), owner=UUID.randomUUID();
        var a=new ShipClaims.Ship(owner,new BlockPos(-42,125,35));
        a.mode=1;
        a.load=a.simulate=a.claimed=true;
        a.chunks.addAll(List.of(34L,-6L,Long.MAX_VALUE));
        f.ships.put(id,a);
        var restored=new ShipClaims.Fleet(f.save(new CompoundTag(),null),null);
        var b=restored.ships.get(id);
        assert b.owner.equals(owner) && b.offset.equals(a.offset) && b.mode==1;
        assert b.load && b.simulate && b.claimed && b.chunks.equals(a.chunks);
        assert restored.index.isEmpty();
        System.out.println("Ship state round trip passed");
    }
}
