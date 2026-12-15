package vn.minerua.lumen;

record Sunlight(float x, float y, float z, float strength, float reach) {
    static Sunlight of(float radians, float rainBrightness, float pathDegrees, boolean shader) {
        // SkyRenderer's Y(-90) * Iris Z(path) * X(angle), applied to world up.
        double tilt = Math.toRadians(pathDegrees);
        double up = Math.cos(radians);
        float y = (float)(up * Math.cos(tilt));
        float intensity = Math.clamp((float)Math.min(y, up) * 4f, 0f, 1f) * Math.clamp(rainBrightness, 0f, 1f);
        return new Sunlight(-(float)Math.sin(radians), y, (float)(-up * Math.sin(tilt)),
                intensity * (shader ? 0.16f : 0.23f), shader ? 2.4f : 10f);
    }
}
