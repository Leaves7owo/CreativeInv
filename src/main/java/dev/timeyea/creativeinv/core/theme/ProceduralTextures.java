package dev.timeyea.creativeinv.core.theme;

/**
 * Small, deterministic, client-independent generators for the optional surface
 * textures. All arrays are plain ARGB pixel data so they can be unit-tested
 * without loading any Minecraft classes.
 *
 * <p>Layout contract (shared with resource-pack overrides): a single 32x32
 * panel tile. Borders, corner shape and bevels are always drawn by the theme,
 * never by the texture, so the surface layer only changes the inner fill.</p>
 *
 * <p>The pattern is independent of the palette: every colour is derived from
 * the supplied palette, so the same pattern also works on dark themes. Dark
 * palettes get a reduced grain strength so the panel stays calm.</p>
 */
public final class ProceduralTextures {
    public static final int PANEL_SIZE = 32;
    private static final double TAU = Math.PI * 2.0;

    private ProceduralTextures() {
    }

    public static int[] panel(SurfaceTexture surface, Palette palette) {
        int size = PANEL_SIZE;
        int[] out = new int[size * size];
        int base = palette.bg() | 0xFF000000;
        int seed = surface.ordinal() * 977 + 31;
        float strength = Colors.luminance(palette.bg()) < 0.5F ? 0.65F : 1.0F;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float grain = switch (surface) {
                    case PAPER -> paperGrain(x, y, size, seed);
                    case FINE_PAPER -> finePaperGrain(x, y, size, seed);
                    case STONE -> stoneGrain(x, y, size, seed);
                    case CANVAS -> canvasGrain(x, y, size, seed);
                    case LEATHER -> leatherGrain(x, y, size, seed);
                    case PLASTER -> plasterGrain(x, y, size, seed);
                    case MICRO -> microGrain(x, y, size, seed);
                    default -> 0.0F;
                };
                out[y * size + x] = Colors.brighten(base, grain * strength);
            }
        }
        return out;
    }

    private static float paperGrain(int x, int y, int size, int seed) {
        float wave = (float)(Math.sin(TAU * (x * 2 + y) / size + seed * 0.013)
                + 0.6 * Math.sin(TAU * (x - y * 3) / size + 1.7)
                + 0.4 * Math.sin(TAU * (x * 3 - y * 2) / size + 0.4));
        float noise = noise(x, y, seed);
        return wave * 0.012F + noise * 0.034F;
    }

    private static float finePaperGrain(int x, int y, int size, int seed) {
        float wave = (float)(Math.sin(TAU * (x * 4 + y * 2) / size + 0.9)
                + 0.5 * Math.sin(TAU * (x * 2 - y * 5) / size + 2.4));
        float noise = noise(x, y, seed);
        return wave * 0.006F + noise * 0.018F;
    }

    private static float stoneGrain(int x, int y, int size, int seed) {
        float wave = (float)(Math.sin(TAU * (x * 2 - y) / size + seed * 0.01)
                + 0.5 * Math.sin(TAU * (x + y * 3) / size + 1.1));
        int block = hash(x / 2, y / 2, seed + 7) & 0xFF;
        float noise = noise(x, y, seed) * 0.65F + (block / 255.0F - 0.5F) * 0.35F;
        return wave * 0.014F + noise * 0.038F;
    }

    /**
     * Canvas / coarse linen: a visible warp-and-weft cross weave with a little
     * fibre noise. Kept near neutral so warm light themes keep their paper feel.
     */
    private static float canvasGrain(int x, int y, int size, int seed) {
        float warp = (float)Math.sin(TAU * x * 4.0 / size + seed * 0.009);
        float weft = (float)Math.cos(TAU * y * 4.0 / size + 0.6);
        float noise = noise(x, y, seed);
        return (warp + weft) * 0.010F + warp * weft * 0.010F + noise * 0.020F;
    }

    /**
     * Leather: dense irregular grain with gentle low-frequency undulation. It
     * reads as hide on brown and beige palettes without adding strong colour.
     */
    private static float leatherGrain(int x, int y, int size, int seed) {
        float wave = (float)(Math.sin(TAU * (x * 3 + y * 2) / size + seed * 0.017)
                + 0.5 * Math.sin(TAU * (x * 2 - y * 5) / size + 1.3));
        float fine = noise(x, y, seed) * 0.6F + noise(x / 2, y / 2, seed + 11) * 0.4F;
        return wave * 0.010F + fine * 0.026F;
    }

    /**
     * Plaster / stucco: soft low-frequency clouding with only a trace of fine
     * noise, for clean pale themes that want subtle mottling rather than grain.
     */
    private static float plasterGrain(int x, int y, int size, int seed) {
        float cloud = (float)(Math.sin(TAU * (x + y * 2) / size + seed * 0.021)
                + 0.6 * Math.sin(TAU * (x * 2 - y) / size + 1.2)
                + 0.35 * Math.sin(TAU * (x * 3 + y) / size + 2.1));
        return cloud * 0.013F + noise(x, y, seed) * 0.010F;
    }

    /** Micro grain: fine neutral noise, almost texture-free but not flat. */
    private static float microGrain(int x, int y, int size, int seed) {
        return noise(x, y, seed) * 0.014F;
    }

    private static float noise(int x, int y, int seed) {
        int h = hash(x, y, seed);
        return ((h & 0xFFFF) / 32767.5F) - 1.0F;
    }

    private static int hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }
}
