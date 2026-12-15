package vn.minerua.lumen;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;

/** Keep Iris classes out of the vanilla Fabric class loading path. */
final class IrisLight {
    static Float rotation() {
        if (!IrisApi.getInstance().isShaderPackInUse()) return null;
        var pipeline = Iris.getPipelineManager().getPipelineNullable();
        return pipeline == null ? null : pipeline.getSunPathRotation();
    }
}
