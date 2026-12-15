package vn.minerua.lumen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SunlightTest {
    @Test void noSunAtNightOrFullRain() {
        assertEquals(0f, Sunlight.of((float)Math.PI, 1, 0, false).strength());
        assertEquals(0f, Sunlight.of(0, 0, 0, true).strength());
    }

    @Test void tiltedPathPreservesDirectionLength() {
        var noon = Sunlight.of(0, 1, 30, true);
        assertEquals(-0.5f, noon.z(), 0.00001f);
        assertEquals(Math.cos(Math.PI / 6), noon.y(), 0.00001);
        for (int degree = -90; degree <= 90; degree++) {
            var sun = Sunlight.of((float)Math.toRadians(degree), 1, -40, true);
            assertEquals(1f, sun.x()*sun.x() + sun.y()*sun.y() + sun.z()*sun.z(), 0.00001f);
        }
    }

    @Test void shorterContactShadowsWithPacks() {
        var vanilla = Sunlight.of(0, 1, 0, false);
        var iris = Sunlight.of(0, 1, 0, true);
        assertTrue(iris.reach() < vanilla.reach());
        assertTrue(iris.strength() > 0 && iris.strength() < vanilla.strength());
    }
}
