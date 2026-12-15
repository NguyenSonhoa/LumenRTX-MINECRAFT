package vn.minerua.lumen;

/** Count deltas over a moving game interval, since the SDK counters span multiple scenes. */
final class FrameMonitor {
    private long rendered = -1, presented = -1;
    private int ticks;
    private boolean running, warned;

    void reset() {
        ticks = 0;
        rendered = presented = -1;
        running = warned = false;
    }

    String sample(boolean swapchain, boolean confirmed, long frames, long displays) {
        if (!swapchain || frames < 0 || displays < 0) {
            rendered = presented = -1;
            running = false;
        } else if (rendered < 0 || frames < rendered || displays < presented) {
            // On recreation the first nonnegative pair already belongs to the new swapchain.
            rendered = frames;
            presented = displays;
            running = false;
        } else if (frames - rendered >= 15) {
            boolean extra = confirmed && displays - presented > frames - rendered;
            rendered = frames;
            presented = displays;
            if (extra) {
                ticks = 0;
                warned = false;
                if (!running) { running = true; return "confirmed"; }
                return null;
            }
        }
        if (++ticks >= 140 && !warned) {
            running = false;
            warned = true;
            return "waiting";
        }
        return null;
    }
}
