package vn.minerua.lumen;

import java.util.Arrays;

/** Uses rendered frame intervals, never the FSR presentation counter. */
final class RenderTuning {
    enum Mode {
        AUTO, FAST, QUALITY;
        Mode next() { return switch (this) { case AUTO -> FAST; case FAST -> QUALITY; case QUALITY -> AUTO; }; }
    }

    record Cpu(int cores, int threads, int jvmThreads, int l3MiB) {
        static Cpu fallback() {
            return new Cpu(0, 0, Runtime.getRuntime().availableProcessors(), 0);
        }

        // Hardware is only an initial hint. Observed capture time can lengthen the interval.
        boolean constrained() { return jvmThreads < 6 || (cores > 0 && cores < 4); }
        int period(int captureUs, boolean moving) {
            if (moving) return constrained() || captureUs > 2000 ? 4 : 3;
            if (captureUs > 2000 || constrained()) return 6;
            return cores >= 6 && l3MiB >= 32 && captureUs < 1000 ? 4 : 5;
        }
    }

    record Stats(Cpu cpu, int width, int height, int targetFps, int medianUs, int p90Us,
                 int captureUs, int pathsPerPixel, boolean frameGeneration) {}

    private static final int WINDOW = 90;
    private final int[] intervals = new int[WINDOW];
    private long previous;
    private int count, width, height, slow, fast, medianUs, p90Us;
    private int captureUs, measuredRays, targetFps = 60;
    private boolean fg;
    private Mode mode = Mode.AUTO;
    private volatile int rays = 2;
    private volatile Cpu cpu = Cpu.fallback();
    private final int requestedFps;

    RenderTuning(int target) {
        requestedFps = Math.clamp(target, 30, 240);
    }

    synchronized void hardware(Cpu detected) {
        cpu = detected;
        if (mode == Mode.AUTO && p90Us == 0) rays = detected.constrained() ? 1 : 2;
    }

    synchronized void select(Mode selection) {
        mode = selection;
        reset();
    }

    synchronized Mode mode() { return mode; }
    int rays() { return rays; }

    synchronized void reset() {
        previous = 0;
        count = slow = fast = medianUs = p90Us = 0;
        rays = switch (mode) {
            case FAST -> 1;
            case QUALITY -> 3;
            case AUTO -> cpu.constrained() ? 1 : 2;
        };
    }

    synchronized int capturePeriod(boolean moving) {
        return cpu.period(captureUs, moving);
    }

    synchronized void captured(long nanos) {
        int us = (int)Math.clamp(nanos / 1000L, 1L, 100_000L);
        captureUs = captureUs == 0 ? us : (7 * captureUs + us) / 8;
    }

    synchronized Stats stats() {
        return p90Us == 0 ? null : new Stats(cpu, width, height, targetFps, medianUs, p90Us, captureUs, measuredRays, fg);
    }

    synchronized void frame(long now, int w, int h, int cap, boolean generation) {
        int target = cap > 0 ? Math.min(requestedFps, cap) : requestedFps;
        if (width != w || height != h || fg != generation || targetFps != target) {
            width = w;
            height = h;
            fg = generation;
            targetFps = target;
            reset();
        }
        long delta = now - previous;
        boolean first = previous == 0;
        previous = now;
        if (first || delta <= 0) return;
        if (delta > 500_000_000L) {
            count = slow = fast = medianUs = p90Us = 0;
            return;
        }
        intervals[count++] = (int)(delta / 1000);
        if (count < WINDOW) return;
        count = 0;
        Arrays.sort(intervals);
        medianUs = intervals[WINDOW / 2];
        p90Us = intervals[WINDOW * 9 / 10 - 1];
        measuredRays = rays;
        if (mode != Mode.AUTO) return;
        double load = p90Us * (double)targetFps / 1_000_000;
        slow = load > 1.10 ? slow + 1 : 0;
        fast = load < 0.75 ? fast + 1 : 0;
        if (slow >= 2 && rays > 1) {
            rays--;
            slow = 0;
        } else if (fast >= 3 && rays < 2) {
            rays++;
            fast = 0;
        }
    }
}
