package dev.timeyea.creativeinv.core.theme;

import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.config.CoreConfig;
import dev.timeyea.creativeinv.core.gfx.SmoothCorners;
import dev.timeyea.creativeinv.core.screen.slot.Style;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.Nullable;

public final class Theme {
   public static final int PANEL_ALPHA = 156;
   public static final int CHROME_ALPHA = 230;
   private static volatile Theme dark = new Theme(new CoreConfig(), ThemePreset.CLASSIC_DARK);
   private static volatile Theme vanilla = new Theme(new CoreConfig(), ThemePreset.VANILLA);
   private static volatile Theme current = dark;
   private static volatile Style globalStyle = Style.MODERN;
   private static volatile Style activeStyle = Style.MODERN;
   private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
   private final Skin skin;
   private final ThemePreset preset;
   private final Palette palette;
   private final Palette containerPalette;
   private final SlotStyle slots;
   private final GridStyle gridStyle;
   private final SurfaceTexture texture;
   private final int radius;
   private final int containerRadius;
   private final boolean smoothCorners;
   private final float motion;
   private final boolean textShadow;
   private final boolean uiSounds;
   private final boolean blurInGame;
   private final boolean translucentPanels;
   private static final String CONTROL_LOOK = System.getProperty("creativeinv.controlLook", "").trim();

   private Theme(CoreConfig cfg, ThemePreset preset) {
      this.skin = preset.skin();
      this.preset = preset;
      int accent = Colors.fromHex(cfg.accent, Palette.DEFAULT_ACCENT);
      this.palette = preset.palette(accent);
      // Light presets (Porcelain / Ink Paper / Rose / Parchment) keep a light container
      // layer so their containers, insets and slots stay coherent with the panel.
      boolean light = Colors.luminance(this.palette.bg()) > 0.5F;
      this.containerPalette = this.skin == Skin.VANILLA || light ? this.palette : Palette.dark(this.palette.accent());
      this.gridStyle = GridStyle.byId(cfg.gridStyle);
      // The surface pattern is an independent setting: auto consults the theme
      // recommendation table, any explicit choice applies to every theme.
      this.texture = ThemeTextureDefaults.resolve(SurfaceTexture.byId(cfg.surfaceTexture), preset);
      SlotStyle baseSlots = preset.slotStyle(this.palette, this.containerPalette);
      this.slots = baseSlots.withGrid(this.gridStyle, preset.checkerStyle(this.palette, this.containerPalette));
      this.containerRadius = Math.max(0, Math.min(4, cfg.radius));
      this.radius = this.skin == Skin.VANILLA ? 0 : this.containerRadius;
      this.smoothCorners = cfg.smoothCorners;
      this.motion = (float)Math.max(0.0, Math.min(2.0, cfg.motion));
      this.textShadow = preset.textShadow();
      this.uiSounds = cfg.uiSounds;
      this.blurInGame = cfg.blurInGame;
      this.translucentPanels = this.skin == Skin.DARK && preset.translucent() && cfg.translucentPanels;
   }

   public static Theme current() {
      return current;
   }

   public static Theme variant(Style style) {
      return style == Style.VANILLA ? vanilla : dark;
   }

   public static void reload() {
      CoreConfig cfg = ModContext.config();
      ThemePreset preset = ThemePreset.byId(cfg.theme);
      Theme themed = new Theme(cfg, preset);
      // Both style variants resolve to the active preset so Style.MODERN / Style.VANILLA
      // callers (Frost, etc.) always observe the theme the player selected.
      dark = themed;
      vanilla = themed;
      globalStyle = cfg.style();
      SmoothCorners.reset();
      activate(null);

      for (Runnable r : LISTENERS) {
         try {
            r.run();
         } catch (Exception e) {
            ModContext.LOGGER.error("[CreativeInv] theme listener threw", e);
         }
      }
   }

   public static void onChange(Runnable listener) {
      LISTENERS.add(listener);
   }

   public static void activate(@Nullable Style style) {
      activeStyle = style == null ? globalStyle : style;
      current = variant(activeStyle);
   }

   public Skin skin() {
      return this.skin;
   }

   public boolean isVanilla() {
      return this.skin == Skin.VANILLA;
   }

   public boolean isClassicDark() {
      return this.preset == ThemePreset.CLASSIC_DARK;
   }

   /** Light edge colour for classic (square, beveled) chrome panels. */
   public int classicPanelHighlight() {
      return this.isClassicDark() ? this.palette.border() : Colors.brighten(this.palette.bg(), 0.45F);
   }

   /** Dark edge colour for classic (square, beveled) chrome panels. */
   public int classicPanelShadow() {
      return this.isClassicDark() ? this.palette.borderStrong() : Colors.brighten(this.palette.bg(), -0.35F);
   }

   public Palette palette() {
      return this.palette;
   }

   public Palette containerPalette() {
      return this.containerPalette;
   }

   /** Slot/container layer of the active theme (fill, border, bevel and highlight). */
   public SlotStyle slots() {
      return this.slots;
   }

   /** Effective item-well style, selected independently of the theme preset. */
   public GridStyle gridStyle() {
      return this.gridStyle;
   }

   /** Effective surface pattern (procedural or resource-pack overridden) after resolving auto. */
   public SurfaceTexture texture() {
      return this.texture;
   }

   public int radius() {
      return this.radius;
   }

   public int containerRadius() {
      return this.containerRadius;
   }

   public boolean smoothCorners() {
      return this.smoothCorners;
   }

   /** Typography layer: whether UI text carries the drop shadow (all built-in presets: yes). */
   public boolean textShadow() {
      return this.textShadow;
   }

   public float motion() {
      return this.motion;
   }

   public boolean uiSounds() {
      return this.uiSounds;
   }

   public boolean blurInGame() {
      return this.blurInGame;
   }

   public boolean translucentPanels() {
      return this.translucentPanels;
   }

   public int panelAlpha() {
      return this.translucentPanels ? 156 : 255;
   }

   public int panel(int color) {
      return Colors.withAlpha(color, this.panelAlpha());
   }

   public int chrome(int color) {
      return Colors.withAlpha(color, this.translucentPanels ? 230 : 255);
   }

   public int control(int tone) {
      if (this.translucentPanels && !CONTROL_LOOK.isEmpty()) {
         float own = Colors.alpha(tone) / 255.0F;
         if (saturated(tone)) {
            return Colors.withAlpha(tone, Math.round(184.0F * own));
         }

         return switch (CONTROL_LOOK) {
            case "glass" -> this.veil(tone, 1.7F);
            case "smoke" -> Colors.withAlpha(tone, Math.round(102.0F * own));
            case "panel" -> Colors.withAlpha(tone, Math.round(156.0F * own));
            case "outline" -> Colors.withAlpha(tone, Math.round(36.0F * own));
            default -> tone;
         };
      } else {
         return tone;
      }
   }

   public int field(int tone) {
      return this.control(tone);
   }

   private int veil(int tone, float gain) {
      float lo = lightness(this.palette.bg());
      float span = lightness(this.palette.text()) - lo;
      float lift = span == 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, (lightness(tone) - lo) / span));
      return Colors.withAlpha(this.palette.text(), Math.round(Math.min(1.0F, Math.max(0.0F, lift) * gain) * Colors.alpha(tone)));
   }

   private static float lightness(int c) {
      return (Colors.red(c) * 299 + Colors.green(c) * 587 + Colors.blue(c) * 114) / 255000.0F;
   }

   private static boolean saturated(int c) {
      int max = Math.max(Colors.red(c), Math.max(Colors.green(c), Colors.blue(c)));
      int min = Math.min(Colors.red(c), Math.min(Colors.green(c), Colors.blue(c)));
      return max > 0 && max - min > max * 0.25F;
   }

   public int bg() {
      return this.palette.bg();
   }

   public int surface() {
      return this.palette.surface();
   }

   public int border() {
      return this.palette.border();
   }

   public int text() {
      return this.palette.text();
   }

   public int muted() {
      return this.palette.textMuted();
   }

   public int accent() {
      return this.palette.accent();
   }

   public int accentInk() {
      return this.palette.accentInk();
   }
}
