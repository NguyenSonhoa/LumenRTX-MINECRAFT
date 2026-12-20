package vn.minerua.lumen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static vn.minerua.lumen.RenderTuning.Mode.*;

class RenderTuningTest {
    final RenderTuning tuning = new RenderTuning(60);
    long now = 1000;

    void frames(int count, int micros) {
        for (int i = 0; i < count; ++i) tuning.frame(now += micros * 1000L, 1280, 720, 260, false);
    }

    @Test void autoWaitsForSustainedPressureAndRecoversSlowly() {
        tuning.hardware(new RenderTuning.Cpu(8, 16, 8, 96));
        frames(90, 22000);
        assertNull(tuning.stats());
        frames(1, 22000);
        assertEquals(22000, tuning.stats().p90Us());
        assertEquals(2, tuning.rays());
        frames(90, 22000);
        assertEquals(1, tuning.rays());
        assertEquals(2, tuning.stats().pathsPerPixel());
        frames(269, 9000);
        assertEquals(1, tuning.rays());
        frames(1, 9000);
        assertEquals(2, tuning.rays());
        assertEquals(1, tuning.stats().pathsPerPixel());
    }

    @Test void pausesResizesAndModeSwitchesDiscardStaleIntervals() {
        frames(91, 6000);
        assertNotNull(tuning.stats());
        frames(1, 700000);
        assertNull(tuning.stats());
        frames(90, 10000);
        assertNotNull(tuning.stats());
        tuning.frame(now += 3000000, 1600, 900, 260, false);
        assertNull(tuning.stats());
        frames(91, 8000);
        tuning.frame(now += 3000000, 1280, 720, 260, true);
        assertNull(tuning.stats());
    }

    @Test void userCapIsRespectedAndManualSettingsDoNotDrift() {
        tuning.hardware(new RenderTuning.Cpu(8, 16, 8, 96));
        for (int i=0;i<181;i++) tuning.frame(now += 33_333_333L, 800, 600, 30, false);
        assertEquals(30, tuning.stats().targetFps());
        assertEquals(2, tuning.rays());
        tuning.select(FAST);
        frames(450, 5000);
        assertEquals(1, tuning.rays());
        tuning.select(QUALITY);
        frames(450, 30000);
        assertEquals(3, tuning.rays());
        assertEquals(AUTO, AUTO.next().next().next());
    }

    @Test void cpuLimitsAndActualWorkAffectCapture() {
        tuning.hardware(new RenderTuning.Cpu(8, 16, 4, 96));
        assertEquals(1, tuning.rays());
        assertEquals(6, tuning.capturePeriod(false));
        tuning.hardware(new RenderTuning.Cpu(8, 16, 8, 96));
        assertEquals(2, tuning.rays());
        assertEquals(4, tuning.capturePeriod(false));
        assertEquals(3, tuning.capturePeriod(true));
        tuning.captured(2_800_000);
        assertEquals(6, tuning.capturePeriod(false));
        assertEquals(4, tuning.capturePeriod(true));
    }

    @Test void unchangedGridCanBeReusedWithoutMovingThePublishedOrigin() {
        var capture = new SceneCapture();
        var scene = capture.publish(1, 2, 3, null);
        assertSame(scene, capture.publish(1, 2, 3, scene));
        var moved = capture.publish(-1, 4, 3, scene);
        assertSame(scene.runs(), moved.runs());
        assertSame(scene.materials(), moved.materials());
        assertEquals(1, scene.x());
        assertEquals(-1, moved.x());
    }
}
