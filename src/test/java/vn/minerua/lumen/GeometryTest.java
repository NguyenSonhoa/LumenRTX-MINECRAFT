package vn.minerua.lumen;

import java.nio.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeometryTest {
    private static final BlockScene.Blocks SOLID = (x,y,z) -> true;

    @Test void emptySceneHasNoInstances() {
        assertEquals(0, BlockScene.capture(0, 0, 0, (x,y,z) -> false).runs().length);
    }

    @Test void solidRowsMergeToOneInstanceEach() {
        int[] runs = BlockScene.capture(0, 70, 1, SOLID).runs();
        assertEquals(33 * 28, runs.length);
        for (int run : runs) assertEquals(33, run >>> 24);
    }

    @Test void alternatingBlocksFitAllocation() {
        assertEquals(BlockScene.MAX, BlockScene.capture(0, 0, 0, (x,y,z) -> x % 2 == 0).runs().length);
    }

    @Test void changesInvalidateGeometry() {
        var a = BlockScene.capture(0, 10, 0, SOLID);
        assertTrue(a.matches(BlockScene.capture(0, 10, 0, SOLID)));
        assertFalse(a.matches(BlockScene.capture(1, 10, 0, SOLID)));
        assertFalse(a.matches(BlockScene.capture(0, 10, 0, (x,y,z) -> y != 4)));
        assertFalse(a.matches(null));
    }

    @Test void encodedRunsRoundTripFarFromOrigin() {
        int cx = -29999123, cy = 301, cz = 27000000;
        var r = new Random(263);
        Set<List<Integer>> expected = new HashSet<>(), actual = new HashSet<>();
        var scene = BlockScene.capture(cx, cy, cz, (x,y,z) -> r.nextBoolean() && expected.add(List.of(x,y,z)));
        for (int run : scene.runs()) {
            for (int i = 0; i < run >>> 24; i++) {
                assertTrue(actual.add(List.of(cx + (byte)run + i, cy + (byte)(run >>> 8), cz + (byte)(run >>> 16))));
            }
        }
        assertEquals(expected, actual);
    }

    @Test void instanceUsesVulkanLayout() {
        var b = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN);
        var scene = BlockScene.capture(0, 0, 0, (x,y,z) -> x >= -3 && x <= 5 && y == -9 && z == 16);
        RayPass.writeInstance(b, scene.runs()[0], 0xABCDEFFC8899L);
        assertEquals(64, b.position());
        b.flip();
        for (float f : new float[]{9,0,0,-3,0,1,0,-9,0,0,1,16}) assertEquals(f, b.getFloat());
        assertEquals(0xff000000, b.getInt());
        assertEquals(1 << 24, b.getInt());
        assertEquals(0xABCDEFFC8899L, b.getLong());
    }

    @Test void cubeTrianglesCoverAllSixPlanes() {
        var b = ByteBuffer.allocate(36 * 12);
        RayPass.writeCube(b);
        b.flip();
        int[] planes = new int[6];
        for (int t = 0; t < 12; t++) {
            int common = 7, first = 0;
            Set<Integer> points = new HashSet<>();
            for (int j = 0; j < 3; j++) {
                int p = 0;
                for (int i = 0; i < 3; i++) {
                    float f = b.getFloat();
                    assertTrue(f == 0 || f == 1);
                    p |= (int)f << i;
                }
                assertTrue(points.add(p));
                if (j == 0) first = p;
                common &= ~(p ^ first);
            }
            assertEquals(1, Integer.bitCount(common));
            planes[2 * Integer.numberOfTrailingZeros(common) + ((common & first) == 0 ? 0 : 1)]++;
        }
        assertArrayEquals(new int[]{2,2,2,2,2,2}, planes);
    }

    @Test void rayQueryShaderCompilesToSpirv() {
        RayShader.compile(code -> {
            assertEquals(0x07230203, code.order(ByteOrder.LITTLE_ENDIAN).getInt(0));
            assertTrue(code.remaining() > 500);
        });
    }

    @Test void bothAccelerationStructuresHaveOneGeometry() {
        try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
            for (boolean top : new boolean[]{false, true}) {
                var build = RayPass.buildInfo(stack, top, 0x12340000L).get(0);
                assertEquals(1, build.geometryCount());
                var geometry = build.pGeometries().get(0).geometry();
                assertEquals(0x12340000L, top ? geometry.instances().data().deviceAddress()
                        : geometry.triangles().vertexData().deviceAddress());
            }
        }
    }
}
