package vn.minerua.cacheexit.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.concurrent.Executor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vn.minerua.cacheexit.CacheExit;

@Mixin(targets = "baritone.cache.CachedWorld", remap = false)
abstract class CachedWorldMixin implements CacheExit.Cache {
    @Shadow public abstract void save();
    @Unique private final Object cacheExit$lock = new Object();

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
        target = "Ljava/util/concurrent/Executor;execute(Ljava/lang/Runnable;)V"), require = 2, allow = 2)
    private void cacheExit$background(Executor pool, Runnable job) {
        CacheExit.start(pool, job);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void cacheExit$register(CallbackInfo ci) { CacheExit.register(this); }

    @WrapMethod(method = "save")
    private void cacheExit$serialize(Operation<Void> original) {
        synchronized (cacheExit$lock) { original.call(); }
    }

    @Override public void lumenCacheExit$flush() { save(); }
}
