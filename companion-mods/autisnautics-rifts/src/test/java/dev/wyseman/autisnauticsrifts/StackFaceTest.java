package dev.wyseman.autisnauticsrifts;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

import static dev.wyseman.autisnauticsrifts.StackFace.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class StackFaceTest {
    private static final String SKY = "autisnautics:sky_islands";
    private static final String WORLD = "minecraft:overworld";
    private static final StackFace UP = new StackFace(WORLD, 800, SKY, 180);
    private static final StackFace DOWN = new StackFace(SKY, 180, WORLD, 800);

    @Test void migratesOnceAndKeepsTheArrivalHeight() {
        assertEquals(MOVE, UP.check(new StackFace.Existing(SKY, 656, 180)));
        assertEquals(MOVE, DOWN.check(new StackFace.Existing(WORLD, 180, 656)));
        assertEquals(KEEP, UP.check(new StackFace.Existing(SKY, 800, 180)));
        assertEquals(KEEP, DOWN.check(new StackFace.Existing(WORLD, 180, 800)));
    }

    @Test void refusesCustomPortals() {
        assertEquals(CONFLICT, UP.check(new StackFace.Existing(SKY, 700, 180)));
        assertEquals(CONFLICT, DOWN.check(new StackFace.Existing(WORLD, 181, 656)));
        assertEquals(CONFLICT, UP.check(new StackFace.Existing("other:sky", 656, 180)));
    }

    @Test void bundledStackHasTwentyIndependentDirections() throws Exception {
        try (var stream = getClass().getResourceAsStream("/autisnautics-dimension-stack.json")) {
            var preset = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("dimStackPreset");
            assertFalse(preset.get("loop").getAsBoolean());
            var entries = preset.getAsJsonArray("entries");
            var faces = new HashSet<StackFace>();
            for (int i = 1; i < entries.size(); i++) {
                var a = entries.get(i - 1).getAsJsonObject();
                var b = entries.get(i).getAsJsonObject();
                assertTrue(a.get("connectsNext").getAsBoolean());
                assertTrue(b.get("connectsPrevious").getAsBoolean());
                assertFalse(a.get("flipped").getAsBoolean() || b.get("flipped").getAsBoolean());
                String top = a.get("dimensionIdStr").getAsString();
                String bottom = b.get("dimensionIdStr").getAsString();
                int floor = a.get("bottomY").getAsInt();
                int ceiling = b.get("topY").getAsInt();
                faces.add(new StackFace(top, floor, bottom, ceiling));
                faces.add(new StackFace(bottom, ceiling, top, floor));
            }
            assertEquals(20, faces.size());
            assertTrue(faces.contains(UP) && faces.contains(DOWN));
            for (var missing : faces) {
                for (var face : faces) {
                    boolean lost = face.equals(missing);
                    assertEquals(lost ? ADD : KEEP, face.check(lost ? null :
                        new StackFace.Existing(face.to(), face.origin(), face.destination())));
                }
            }
        }
    }
}
