package vn.minerua.lumen;

import oshi.SystemInfo;

/** Uses Minecraft's existing OSHI dependency. No serial numbers, process list or device IDs. */
final class CpuProbe {
    static void start(RenderTuning tuning) {
        Thread.ofVirtual().name("Lumen CPU probe").start(() -> {
            try {
                var cpu = new SystemInfo().getHardware().getProcessor();
                int l3 = cpu.getProcessorCaches().stream().filter(c -> c.getLevel() == 3)
                        .mapToInt(c -> c.getCacheSize() / (1024 * 1024)).max().orElse(0);
                var data = new RenderTuning.Cpu(cpu.getPhysicalProcessorCount(), cpu.getLogicalProcessorCount(),
                        Runtime.getRuntime().availableProcessors(), l3);
                tuning.hardware(data);
                Lumen.LOG.info("CPU {} · {} cores / {} threads · JVM {} · largest L3 {} MiB",
                        cpu.getProcessorIdentifier().getName().strip(), data.cores(), data.threads(), data.jvmThreads(), l3);
            } catch (RuntimeException | LinkageError e) {
                Lumen.LOG.warn("CPU probe unavailable, using JVM processor count");
            }
        });
    }
}
