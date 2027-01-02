package dev.timeyea.creativeinv.core.gfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.theme.Palette;
import dev.timeyea.creativeinv.core.theme.ProceduralTextures;
import dev.timeyea.creativeinv.core.theme.SurfaceTexture;
import dev.timeyea.creativeinv.core.theme.Theme;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side bridge for the optional surface layer. It lazily builds a
 * tiling panel texture from {@link ProceduralTextures} (or from a resource pack
 * override under
 * {@code assets/creativeinv/textures/gui/themes/<surface>/panel.png}),
 * caches it per theme signature and re-creates it after a resource reload or a
 * theme switch.
 *
 * <p>The texture only fills the inner area of a panel. Borders, corner shape and
 * bevels always stay with the theme, so switching the surface pattern never
 * changes the panel outline. Every draw method returns a boolean so callers can
 * keep the original flat-colour rendering as a fallback.</p>
 */
public final class ThemeTextures {
    private static final Map<String, TextureSet> CACHE = new HashMap<>();
    /** Procedural preview tiles for the texture picker, keyed by pattern + background. */
    private static final Map<String, Tex> PREVIEWS = new HashMap<>();
    private static final Set<String> FAILED_PREVIEWS = new HashSet<>();
    @Nullable
    private static String activeKey;
    @Nullable
    private static String failedKey;
    private static boolean listening;
    /** Fast path for repeated panel calls with the same theme within a frame. */
    @Nullable
    private static Theme lastTheme;
    private static int lastRadius = Integer.MIN_VALUE;
    private static boolean lastTextured;
    @Nullable
    private static TextureSet lastSet;

    private ThemeTextures() {
    }

    /**
     * Tiles the theme surface texture inside the inner area of an already filled
     * panel rectangle. The caller is responsible for drawing the theme border and
     * highlight lines afterwards.
     *
     * @return true when a surface texture was drawn
     */
    public static boolean panel(GuiGraphics g, Theme theme, int x, int y, int w, int h, float alpha) {
        TextureSet set = ensure(theme);
        if (set == null || w <= 0 || h <= 0) {
            return false;
        }
        int border = theme.isVanilla() ? 2 : 1;
        int inset = Math.max(border, theme.radius());
        if (w <= inset * 2 || h <= inset * 2) {
            return false;
        }
        drawTiled(g, set.panel(), x + inset, y + inset, w - inset * 2, h - inset * 2, alpha);
        return true;
    }

    /**
     * Draws a picker preview of a surface pattern. Previews are always built
     * from the built-in 32x32 procedural tile (never a resource-pack override)
     * and drawn as whole tiles at an integer scale, so the preview matches the
     * pattern and palette the game will actually render without fractional
     * sampling, cropping or stretching. The caller's rectangle must be a whole
     * multiple of {@code 32 * scale}; it is filled with the palette background
     * first so even a failed texture build degrades gracefully.
     */
    public static void preview(GuiGraphics g, @Nullable SurfaceTexture surface, Palette palette,
            int x, int y, int w, int h, int scale) {
        if (w <= 0 || h <= 0) {
            return;
        }
        g.fill(x, y, x + w, y + h, palette.bg());
        if (surface == null || !surface.textured() || scale <= 0) {
            return;
        }
        Tex tex = previewTex(surface, palette);
        if (tex == null) {
            return;
        }
        int tw = tex.width() * scale;
        int th = tex.height() * scale;
        if (tw > w || th > h) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        for (int dy = 0; dy + th <= h; dy += th) {
            for (int dx = 0; dx + tw <= w; dx += tw) {
                g.blit(tex.id(), x + dx, y + dy, tw, th, 0.0F, 0.0F,
                        tex.width(), tex.height(), tex.width(), tex.height());
            }
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    @Nullable
    private static Tex previewTex(SurfaceTexture surface, Palette palette) {
        listen();
        String key = surface.id() + "_" + Integer.toHexString(palette.bg());
        Tex existing = PREVIEWS.get(key);
        if (existing != null) {
            return existing;
        }
        if (FAILED_PREVIEWS.contains(key)) {
            return null;
        }
        try {
            int size = ProceduralTextures.PANEL_SIZE;
            int[] pixels = ProceduralTextures.panel(surface, palette);
            NativeImage image = new NativeImage(size, size, true);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    image.setPixelRGBA(x, y, toAbgr(pixels[y * size + x]));
                }
            }
            ResourceLocation id = ModContext.id("dynamic/theme_previews/" + key);
            DynamicTexture texture = new DynamicTexture(image);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            Tex tex = new Tex(id, size, size);
            PREVIEWS.put(key, tex);
            return tex;
        } catch (Exception e) {
            FAILED_PREVIEWS.add(key);
            ModContext.LOGGER.warn("[CreativeInv] Could not build {} preview texture; using flat colour: {}",
                    surface.id(), e.toString());
            return null;
        }
    }

   /** Builds the active theme's panel texture ahead of the first frame so it does not hitch there. */
   public static void prewarm(Theme theme) {
      ensure(theme);
   }

   @Nullable
   private static TextureSet ensure(Theme theme) {
        SurfaceTexture surface = theme.texture();
        int radius = theme.radius();
        if (theme == lastTheme && radius == lastRadius) {
            if (!lastTextured) {
                return null;
            }
            if (lastSet != null && activeKey != null && CACHE.get(activeKey) == lastSet) {
                return lastSet;
            }
            if (lastSet == null && activeKey != null && activeKey.equals(failedKey)) {
                return null;
            }
        }
        if (!surface.textured()) {
            if (activeKey != null) {
                releaseAll();
                activeKey = null;
                failedKey = null;
            }
            lastTheme = theme;
            lastRadius = radius;
            lastTextured = false;
            lastSet = null;
            return null;
        }
        listen();
        Palette p = theme.palette();
        String key = surface.id()
                + "_" + Integer.toHexString(p.bg())
                + "_" + Integer.toHexString(p.surface())
                + "_" + Integer.toHexString(p.border())
                + "_" + Integer.toHexString(p.borderStrong())
                + "_r" + radius;
        if (activeKey == null || !activeKey.equals(key)) {
            releaseAll();
            activeKey = key;
            failedKey = null;
        }
        TextureSet existing = CACHE.get(key);
        if (existing != null) {
            remember(theme, radius, existing);
            return existing;
        }
        if (key.equals(failedKey)) {
            remember(theme, radius, null);
            return null;
        }
        try {
            TextureSet built = build(theme, surface, p, key);
            CACHE.put(key, built);
            remember(theme, radius, built);
            return built;
        } catch (Exception e) {
            failedKey = key;
            remember(theme, radius, null);
            ModContext.LOGGER.warn("[CreativeInv] Could not build {} surface textures; falling back to flat colours: {}", surface.id(), e.toString());
            return null;
        }
    }

    private static void remember(Theme theme, int radius, @Nullable TextureSet set) {
        lastTheme = theme;
        lastRadius = radius;
        lastTextured = true;
        lastSet = set;
    }

    private static TextureSet build(Theme theme, SurfaceTexture surface, Palette palette, String key) {
        Tex panel = null;
        try {
            panel = create(surface, key, "panel",
                    ProceduralTextures.PANEL_SIZE, ProceduralTextures.PANEL_SIZE,
                    ProceduralTextures.panel(surface, palette));
            return new TextureSet(panel);
        } catch (Exception e) {
            releaseQuietly(panel);
            throw e;
        }
    }

    private static Tex create(SurfaceTexture surface, String key, String part, int fallbackW, int fallbackH,
            int[] pixels) {
        NativeImage image = readOverride(surface, part);
        int w = fallbackW;
        int h = fallbackH;
        if (image != null) {
            int ow = image.getWidth();
            int oh = image.getHeight();
            boolean valid = ow > 0 && oh > 0 && ow <= 512 && oh <= 512;
            if (valid) {
                w = ow;
                h = oh;
            } else {
                ModContext.LOGGER.warn("[CreativeInv] Ignoring {} {}/{} texture: invalid size {}x{}",
                        "tile", surface.id(), part, ow, oh);
                image.close();
                image = null;
            }
        }
        if (image == null) {
            image = new NativeImage(w, h, true);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    image.setPixelRGBA(x, y, toAbgr(pixels[y * w + x]));
                }
            }
        }
        ResourceLocation id = ModContext.id("dynamic/themes/" + key + "/" + part);
        DynamicTexture texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return new Tex(id, w, h);
    }

    @Nullable
    private static NativeImage readOverride(SurfaceTexture surface, String part) {
        ResourceLocation file = ModContext.id("textures/gui/themes/" + surface.id() + "/" + part + ".png");
        try {
            ResourceManager resources = Minecraft.getInstance().getResourceManager();
            Optional<Resource> resource = resources.getResource(file);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream in = resource.get().open()) {
                return NativeImage.read(in);
            }
        } catch (Exception e) {
            ModContext.LOGGER.warn("[CreativeInv] Could not read theme texture {}: {}", file, e.toString());
            return null;
        }
    }

    private static void drawTiled(GuiGraphics g, Tex tex, int x, int y, int w, int h, float alpha) {
        if (w <= 0 || h <= 0 || tex.width() <= 0 || tex.height() <= 0 || alpha <= 0.004F) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        for (int dx = 0; dx < w; dx += tex.width()) {
            int pw = Math.min(tex.width(), w - dx);
            for (int dy = 0; dy < h; dy += tex.height()) {
                int ph = Math.min(tex.height(), h - dy);
                g.blit(tex.id(), x + dx, y + dy, pw, ph, 0.0F, 0.0F, pw, ph, tex.width(), tex.height());
            }
        }
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    private static void releaseQuietly(@Nullable Tex tex) {
        if (tex != null) {
            try {
                Minecraft.getInstance().getTextureManager().release(tex.id());
            } catch (Exception ignored) {
            }
        }
    }

    private static void releaseAll() {
        try {
            TextureManager textures = Minecraft.getInstance().getTextureManager();
            for (TextureSet set : CACHE.values()) {
                for (Tex tex : set.textures()) {
                    textures.release(tex.id());
                }
            }
            for (Tex tex : PREVIEWS.values()) {
                textures.release(tex.id());
            }
        } catch (Exception e) {
            ModContext.LOGGER.warn("[CreativeInv] Could not release theme textures: {}", e.toString());
        }
        CACHE.clear();
        PREVIEWS.clear();
        FAILED_PREVIEWS.clear();
    }

    private static void listen() {
        if (!listening && Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager reloadable) {
            listening = true;
            reloadable.registerReloadListener((ResourceManagerReloadListener) manager -> {
                if (RenderSystem.isOnRenderThread()) {
                    reset();
                } else {
                    // TextureManager.release must run on the render thread; the reload listener
                    // can run on a worker thread. Defer the whole reset so the maps and the
                    // registered DynamicTextures are only touched on the render thread.
                    Minecraft.getInstance().execute(ThemeTextures::reset);
                }
            });
        }
    }

    private static void reset() {
        releaseAll();
        activeKey = null;
        failedKey = null;
        lastTheme = null;
        lastRadius = Integer.MIN_VALUE;
        lastTextured = false;
        lastSet = null;
    }

    private static int toAbgr(int argb) {
        return argb & 0xFF000000
                | (argb & 0x000000FF) << 16
                | argb & 0x0000FF00
                | (argb & 0x00FF0000) >>> 16;
    }

    private record Tex(ResourceLocation id, int width, int height) {
    }

    private record TextureSet(Tex panel) {
        List<Tex> textures() {
            return List.of(this.panel);
        }
    }
}
