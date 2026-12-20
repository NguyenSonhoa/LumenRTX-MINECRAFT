package vn.minerua.lumen;

import java.util.Arrays;

/** Horizontal runs of opaque full cubes. All positions are relative to an integer origin. */
record BlockScene(int x, int y, int z, int[] runs, int[] materials) {
    static final int R = 16, BELOW = 10, ABOVE = 17;
    static final int WIDTH = 2 * R + 1, VOLUME = WIDTH * WIDTH * (BELOW + ABOVE + 1);
    static final int MAX = (R + 1) * (R * 2 + 1) * (BELOW + ABOVE + 1);

    interface Blocks { boolean opaque(int x, int y, int z); }
    interface Material { int at(int x, int y, int z); }

    // Zero is air. Store an opaque sentinel plus the emitted light in the top byte.
    static int pack(int rgb, int emission) {
        return ((1 + Math.clamp(emission, 0, 15)) << 24) | (rgb & 0xffffff);
    }

    static BlockScene capture(int cx, int cy, int cz, Blocks blocks) {
        return captureMaterials(cx, cy, cz, (x,y,z) -> blocks.opaque(x,y,z) ? pack(0xffffff, 0) : 0);
    }

    static BlockScene captureMaterials(int cx, int cy, int cz, Material material) {
        int[] cells = new int[VOLUME];
        int index = 0;
        for (int y = -BELOW; y <= ABOVE; y++)
            for (int z = -R; z <= R; z++)
                for (int x = -R; x <= R; x++)
                    cells[index++] = material.at(cx + x, cy + y, cz + z);
        return encode(cx, cy, cz, cells);
    }

    // The caller transfers ownership. Published arrays remain immutable while Vulkan consumes them.
    static BlockScene encode(int cx, int cy, int cz, int[] cells) {
        int[] runs = new int[MAX];
        int index = 0;
        int n = 0;
        for (int y = -BELOW; y <= ABOVE; y++) {
            for (int z = -R; z <= R; z++) {
                int start = -R;
                for (int x = -R; x <= R + 1; x++) {
                    if (x <= R && cells[index++] != 0) continue;
                    if (x > start) runs[n++] = (start & 255) | ((y & 255) << 8) | ((z & 255) << 16) | ((x - start) << 24);
                    start = x + 1;
                }
            }
        }
        return new BlockScene(cx, cy, cz, Arrays.copyOf(runs, n), cells);
    }

    boolean matches(BlockScene other) {
        return other != null && x == other.x && y == other.y && z == other.z && Arrays.equals(materials, other.materials);
    }
}
