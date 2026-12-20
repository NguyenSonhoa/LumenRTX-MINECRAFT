package vn.minerua.lumen;

record Sunlight(float x, float y, float z, float daylight, float strength, float reach) {
    // Radius of the apparent solar disc at unit distance (0.53 degree diameter).
    static final float DISC_SLOPE = (float)Math.tan(Math.toRadians(0.53 / 2));

    static Sunlight of(float radians, float rainBrightness, float pathDegrees, boolean shader) {
        // SkyRenderer's Y(-90) * Iris Z(path) * X(angle), applied to world up.
        double tilt = Math.toRadians(pathDegrees);
        double up = Math.cos(radians);
        float y = (float)(up * Math.cos(tilt));
        float intensity = Math.clamp((float)Math.min(y, up) * 4f, 0f, 1f) * Math.clamp(rainBrightness, 0f, 1f);
        // These are direct-light fractions in linear RGB. Iris already provides large-scale shadows.
        return new Sunlight(-(float)Math.sin(radians), y, (float)(-up * Math.sin(tilt)), intensity,
                intensity * (shader ? 0.21f : 0.56f), shader ? 2.4f : 10f);
    }
}
