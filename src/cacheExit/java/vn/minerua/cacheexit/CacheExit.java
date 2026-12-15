package vn.minerua.cacheexit;

import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.slf4j.LoggerFactory;

public final class CacheExit implements ClientModInitializer {
    public interface Cache { void lumenCacheExit$flush(); }
    private static final Map<Cache, Boolean> worlds = new WeakHashMap<>();
    private static final Set<ThreadPoolExecutor> pools = new HashSet<>();
    private static final ThreadFactory background = Thread.ofPlatform()
            .name("CacheExit-worker-", 1).daemon(true).factory();

    public static synchronized void register(Cache world) { worlds.put(world, true); }

    public static void start(Executor executor, Runnable job) {
        if (!(executor instanceof ThreadPoolExecutor pool)) {
            executor.execute(job);
            return;
        }
        synchronized (CacheExit.class) { pools.add(pool); }
        // The two recurring jobs block forever and cannot let a pooled worker retire.
        background.newThread(job).start();
    }

    @Override public void onInitializeClient() {
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> finish());
    }

    private static void finish() {
        List<Cache> pending;
        List<ThreadPoolExecutor> retiring;
        synchronized (CacheExit.class) {
            pending = List.copyOf(worlds.keySet());
            retiring = List.copyOf(pools);
        }
        var log = LoggerFactory.getLogger("CacheExit");
        for (var cache : pending) {
            try { cache.lumenCacheExit$flush(); }
            catch (RuntimeException e) { log.warn("Could not flush world cache", e); }
        }
        // Leave ordinary save tasks alive and allow idle workers to retire.
        // Keep accepting any final tasks from the normal game disconnect sequence.
        for (var pool : retiring) {
            pool.setKeepAliveTime(1, TimeUnit.SECONDS);
            pool.allowCoreThreadTimeOut(true);
        }
        log.info("CacheExit processed {} world caches and {} worker pools", pending.size(), retiring.size());
    }
}
