package dev.wyseman.mithrilretrogen;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
final class MithrilCandidates {
    record Position(int x, int y, int z) {}
    static List<Position> positions(long seed, int chunkX, int chunkZ) {
        Random random = new Random(seed ^ ((long) chunkX * 341873128712L) ^ ((long) chunkZ * 132897987541L) ^ 0x4d49544852494cL);
        List<Position> result = new ArrayList<>();
        for (int vein = 0; vein < 7; vein++) {
            int x = 2 + random.nextInt(12), z = 2 + random.nextInt(12), y = -62 + random.nextInt(24);
            for (int block = 0; block < 3; block++) {
                result.add(new Position(chunkX * 16 + x, y, chunkZ * 16 + z));
                switch (random.nextInt(6)) {
                    case 0 -> x++; case 1 -> x--; case 2 -> z++; case 3 -> z--;
                    case 4 -> y++; default -> y--;
                }
                x = Math.clamp(x, 1, 14); z = Math.clamp(z, 1, 14); y = Math.clamp(y, -63, -38);
            }
        }
        return result;
    }
}
