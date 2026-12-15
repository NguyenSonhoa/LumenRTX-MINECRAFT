package vn.minerua.lumen;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class LightingTest {
    @Test void materialGridMatchesShaderAddressing() {
        var volume = BlockScene.captureMaterials(56, 80, -29, (x,y,z) -> BlockScene.pack(
                ((x-40)<<16) | ((y-70)<<8) | (z+45), y-70));
        int width = BlockScene.WIDTH;
        assertEquals(BlockScene.VOLUME, volume.materials().length);
        for (int y = 0; y <= BlockScene.BELOW + BlockScene.ABOVE; y++)
            for (int z = 0; z < width; z++) for (int x = 0; x < width; x++) {
                int entry = volume.materials()[(y * width + z) * width + x];
                assertEquals(x, (entry >>> 16) & 255);
                assertEquals(y, (entry >>> 8) & 255);
                assertEquals(z, entry & 255);
                assertEquals(1 + Math.min(15, y), entry >>> 24);
            }
    }

    @Test void airBlackAndEmissionAreDistinct() {
        assertNotEquals(0, BlockScene.pack(0,0));
        assertEquals(0x01000000, BlockScene.pack(0,-1));
        assertEquals(0x10fedcba, BlockScene.pack(0xfffedcba,16));
    }

    @Test void materialChangesRefreshWithoutSplittingGeometry() {
        var a = BlockScene.captureMaterials(0,0,0, (x,y,z) -> BlockScene.pack(0x7f0000,0));
        var b = BlockScene.captureMaterials(0,0,0, (x,y,z) -> BlockScene.pack(x==0?0x00ff00:0x7f0000,0));
        var c = BlockScene.captureMaterials(0,0,0, (x,y,z) -> BlockScene.pack(0x7f0000,15));
        assertArrayEquals(a.runs(), b.runs());
        assertFalse(a.matches(b));
        assertFalse(a.matches(c));
    }

    @Test void materialsFitTwoVulkanUpdateCommands() {
        assertTrue((long)BlockScene.VOLUME*4 < 128 * 1024);
        assertEquals(2, (BlockScene.VOLUME + 16383) / 16384);
    }
}
