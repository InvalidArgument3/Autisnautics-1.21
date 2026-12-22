package dev.wyseman.mithrilretrogen;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MithrilCandidatesTest {
    @Test void deterministicAndBoundedAcrossNegativeAndPositiveChunks() {
        for (int x=-100;x<100;x++) for (int z=-10;z<10;z++) {
            var positions = MithrilCandidates.positions(12345L,x,z);
            assertEquals(positions, MithrilCandidates.positions(12345L,x,z));
            assertEquals(21,positions.size());
            for (var p:positions) {
                assertTrue(p.x()>=x*16+1 && p.x()<=x*16+14);
                assertTrue(p.z()>=z*16+1 && p.z()<=z*16+14);
                assertTrue(p.y()>=-63 && p.y()<=-38);
            }
        }
    }
    @Test void distinctChunksAndSeedsHaveDifferentCandidates() {
        assertNotEquals(MithrilCandidates.positions(1,0,0),MithrilCandidates.positions(2,0,0));
        assertNotEquals(MithrilCandidates.positions(1,0,0),MithrilCandidates.positions(1,1,0));
    }
}
