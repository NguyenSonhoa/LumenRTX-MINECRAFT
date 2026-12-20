package vn.minerua.lumen;

import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import static vn.minerua.lumen.BlockScene.*;

/** One client-thread scratch grid. Never retain a chunk, section or level between updates. */
final class SceneCapture {
    private int[] scratch = new int[VOLUME];
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    BlockScene read(ClientLevel level, BlockPos center, boolean colors, BlockScene previous) {
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();
        int minX = cx - R, minY = cy - BELOW, minZ = cz - R;
        Arrays.fill(scratch, 0);
        for (int iz = minZ >> 4; iz <= (cz + R) >> 4; iz++) {
            for (int ix = minX >> 4; ix <= (cx + R) >> 4; ix++) {
                var chunk = level.getChunkSource().getChunk(ix, iz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                int x0 = Math.max(ix << 4, minX), x1 = Math.min((ix << 4) + 15, cx + R);
                int z0 = Math.max(iz << 4, minZ), z1 = Math.min((iz << 4) + 15, cz + R);
                for (int sy = minY >> 4; sy <= (cy + ABOVE) >> 4; sy++) {
                    int sectionIndex = chunk.getSectionIndexFromSectionY(sy);
                    if (sectionIndex < 0 || sectionIndex >= chunk.getSections().length) continue;
                    var section = chunk.getSection(sectionIndex);
                    if (section.hasOnlyAir()) continue;
                    int y0 = Math.max(sy << 4, minY), y1 = Math.min((sy << 4) + 15, cy + ABOVE);
                    for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
                        int offset = ((y - minY) * WIDTH + z - minZ) * WIDTH + x0 - minX;
                        for (int x = x0; x <= x1; x++, offset++) {
                            var block = section.getBlockState(x & 15, y & 15, z & 15);
                            if (!block.isSolidRender()) continue;
                            if (colors) {
                                int rgb = block.getMapColor(level, pos.set(x, y, z)).col;
                                scratch[offset] = pack(rgb == 0 ? 0x999999 : rgb, block.getLightEmission());
                            } else scratch[offset] = pack(0xffffff, block.getLightEmission());
                        }
                    }
                }
            }
        }
        return publish(cx, cy, cz, previous);
    }

    BlockScene publish(int x, int y, int z, BlockScene previous) {
        if (previous != null && Arrays.equals(previous.materials(), scratch)) {
            if (x == previous.x() && y == previous.y() && z == previous.z()) return previous;
            return new BlockScene(x, y, z, previous.runs(), previous.materials());
        }
        var result = encode(x, y, z, scratch);
        scratch = new int[VOLUME];
        return result;
    }
}
