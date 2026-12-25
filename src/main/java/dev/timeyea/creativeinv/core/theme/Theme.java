package dev.timeyea.creativeinv.core.theme;

import dev.timeyea.creativeinv.core.ModContext;
import dev.timeyea.creativeinv.core.config.CoreConfig;
import dev.timeyea.creativeinv.core.screen.slot.Layout;
import dev.timeyea.creativeinv.core.screen.slot.Style;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class Theme {
   @Deprecated
   public static final ResourceLocation HEADING_FONT = PixelFont.DEFAULT.id();
   public static final int PANEL_ALPHA = 156;
   public static final int CHROME_ALPHA = 230;
   private static volatile Theme dark = new Theme(new CoreConfig(), ThemePreset.GRAPHITE);
   private static volatile Theme vanilla = new Theme(new CoreConfig(), ThemePreset.VANILLA);
   private static volatile Theme current = dark;
   private static volatile Style globalStyle = Style.MODERN;
   private static volatile Style activeStyle = Style.MODERN;
   @Nullable
   private static volatile Supplier<Style> activeResolver;
   private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
   private static int panelDepth;
   private final Skin skin;
   private final Palette palette;
   private final Palette containerPalette;
   private final SlotStyle slots;
   private final GridStyle gridStyle;
   private final SurfaceTexture texture;
   private final int radius;
   private final int containerRadius;
   private final boolean smoothCorners;
   private final float motion;
   private final boolean headingFont;
   private final boolean textShadow;
   private final PixelFont pixelFont;
   private final boolean transitions;
   private final boolean uiSounds;
   private final boolean toasts;
   private final boolean blurInGame;
   private final boolean translucentPanels;
   private static final String CONTROL_LOOK = System.getProperty("creativeinv.controlLook", "").trim();
   private static int rowDepth;
   private static final float REST_LIFT = 0.06F;

   private Theme(CoreConfig cfg, ThemePreset preset) {
      this.skin = preset.skin();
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
      this.headingFont = cfg.headingFont && this.skin != Skin.VANILLA;
      this.textShadow = preset.textShadow();
      this.pixelFont = PixelFont.parse(cfg.pixelFont);
      this.transitions = cfg.transitions;
      this.uiSounds = cfg.uiSounds;
      this.toasts = cfg.toasts;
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
      Supplier<Style> resolver = activeResolver;
      Style style = null;
      if (resolver != null) {
         try {
            style = resolver.get();
         } catch (Exception e) {
            ModContext.LOGGER.warn("[CreativeInv] style resolver threw: {}", e.toString());
         }
      }

      activate(style);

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

   public static void setActiveStyleResolver(@Nullable Supplier<Style> resolver) {
      activeResolver = resolver;
   }

   public static void activate(@Nullable Style style) {
      activeStyle = style == null ? globalStyle : style;
      current = variant(activeStyle);
   }

   public static Style globalStyle() {
      return globalStyle;
   }

   public static Style activeStyle() {
      return activeStyle;
   }

   public Skin skin() {
      return this.skin;
   }

   public boolean isVanilla() {
      return this.skin == Skin.VANILLA;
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

   @Deprecated
   public static boolean customLayout() {
      return ModContext.config().layout() != Layout.VANILLA;
   }

   public float motion() {
      return this.motion;
   }

   public boolean transitions() {
      return this.transitions;
   }

   public boolean uiSounds() {
      return this.uiSounds;
   }

   public boolean toasts() {
      return this.toasts;
   }

   public boolean blurInGame() {
      return this.blurInGame;
   }

   public boolean translucentPanels() {
      return this.translucentPanels;
   }

   public int panelAlpha() {
      return this.translucentPanels && panelDepth == 0 ? 156 : 255;
   }

   public int chromeAlpha() {
      return this.translucentPanels && panelDepth == 0 ? 230 : 255;
   }

   public int panel(int color) {
      return Colors.withAlpha(color, this.panelAlpha());
   }

   public int chrome(int color) {
      return Colors.withAlpha(color, this.chromeAlpha());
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

   public int controlEdge(int tone) {
      if (this.translucentPanels && !CONTROL_LOOK.isEmpty() && !saturated(tone)) {
         float own = Colors.alpha(tone) / 255.0F;

         return switch (CONTROL_LOOK) {
            case "glass" -> this.veil(tone, 1.5F);
            case "smoke" -> this.veil(tone, 1.4F);
            case "panel" -> Colors.withAlpha(tone, Math.round(208.0F * own));
            case "outline" -> this.veil(tone, 1.9F);
            default -> tone;
         };
      } else {
         return tone;
      }
   }

   public static void enterRow() {
      rowDepth++;
   }

   public static void exitRow() {
      if (rowDepth > 0) {
         rowDepth--;
      }
   }

   public static boolean setIn() {
      return rowDepth > 0;
   }

   public int field(int tone) {
      if (!setIn()) {
         return this.control(tone);
      } else {
         return saturated(tone) ? tone : this.veil(tone, 2.6F, 0.06F);
      }
   }

   public int fieldEdge(int tone) {
      return !setIn() ? this.controlEdge(tone) : Colors.withAlpha(tone, Math.round(Colors.alpha(tone) * chroma(tone)));
   }

   public int fieldLine(int tone) {
      return Colors.lerp(this.veil(tone, 1.4F), tone, chroma(tone));
   }

   private static float chroma(int c) {
      int max = Math.max(Colors.red(c), Math.max(Colors.green(c), Colors.blue(c)));
      int min = Math.min(Colors.red(c), Math.min(Colors.green(c), Colors.blue(c)));
      return max == 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, ((float)(max - min) / max - 0.1F) / 0.4F));
   }

   private int veil(int tone, float gain, float from) {
      float lo = lightness(this.palette.bg());
      float span = lightness(this.palette.text()) - lo;
      float lift = span == 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, (lightness(tone) - lo) / span));
      return Colors.withAlpha(this.palette.text(), Math.round(Math.min(1.0F, Math.max(0.0F, lift - from) * gain) * Colors.alpha(tone)));
   }

   private int veil(int tone, float gain) {
      return this.veil(tone, gain, 0.0F);
   }

   private static float lightness(int c) {
      return (Colors.red(c) * 299 + Colors.green(c) * 587 + Colors.blue(c) * 114) / 255000.0F;
   }

   private static boolean saturated(int c) {
      int max = Math.max(Colors.red(c), Math.max(Colors.green(c), Colors.blue(c)));
      int min = Math.min(Colors.red(c), Math.min(Colors.green(c), Colors.blue(c)));
      return max > 0 && max - min > max * 0.25F;
   }

   public static void enterPanel() {
      panelDepth++;
   }

   public static void exitPanel() {
      if (panelDepth > 0) {
         panelDepth--;
      }
   }

   public static boolean onPanel() {
      return panelDepth > 0;
   }

   public PixelFont pixelFont() {
      return this.pixelFont;
   }

   public net.minecraft.network.chat.Style headingStyle() {
      return this.headingFont ? net.minecraft.network.chat.Style.EMPTY.withFont(this.pixelFont.id()) : net.minecraft.network.chat.Style.EMPTY;
   }

   public int ms(int base) {
      return Math.round(base * this.motion);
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
