package dev.timeyea.creativeinv.core.theme;

import org.jetbrains.annotations.Nullable;

/**
 * Slot layer of a theme: the surface, border and bevel of item wells and container
 * insets. It is deliberately separate from the chrome {@link Palette} so a light
 * theme can keep its item grid light and coherent with the panel while dark themes
 * keep deep wells for item contrast.
 *
 * <p>Layering: {@link Palette} is the panel / text / control layer, this record is
 * the container layer, and {@link Skin} plus the preset flags decide the chrome
 * (rounded vs. flat) and translucency.</p>
 *
 * <p>{@code altFill} is a second well colour for a checkerboard grid: when it differs
 * from {@code fill}, wells alternate between the two colours.</p>
 *
 * <p>Every colour a grid style draws with lives in this record, including the checker
 * second fill and the bevel edges, and is supplied by the theme preset. Grid styles
 * only decide shape (flat, checkerboard, rounded card, inset bevel); this class never
 * reads a chrome {@link Palette} on its own.</p>
 */
public record SlotStyle(int fill, int altFill, int border, int innerShadow, int innerHighlight, int highlight,
                        int bevelDark, int bevelLight) {

    /** Convenience constructor: derives the bevel edges from the fill for ad-hoc styles. */
    public SlotStyle(int fill, int altFill, int border, int innerShadow, int innerHighlight, int highlight) {
        this(fill, altFill, border, innerShadow, innerHighlight, highlight, deriveBevelDark(fill), deriveBevelLight(fill));
    }

    /** Whether wells use a two-colour checkerboard fill instead of a single flat/beveled fill. */
    public boolean checker() {
        return this.altFill != this.fill;
    }

    /** Fill colour for a well; {@code alternate} selects the checkerboard second colour. */
    public int fill(boolean alternate) {
        return alternate ? this.altFill : this.fill;
    }

    /**
     * Returns this slot layer adjusted for a concrete grid style override:
     * checkerboard grids use the theme-supplied {@code checker} layer (or derive a subtle
     * second colour from {@code fill} as a fallback), and every other style collapses
     * {@code altFill} back to {@code fill}.
     */
    public SlotStyle withGrid(GridStyle style) {
        return withGrid(style, null);
    }

    /**
     * Returns this slot layer adjusted for a concrete grid style override.
     *
     * @param checker the theme-supplied checkerboard layer (its {@code fill} and
     *                {@code altFill} are the two square colours), or {@code null} to
     *                derive a fallback from this layer's fill
     */
    public SlotStyle withGrid(GridStyle style, @Nullable SlotStyle checker) {
        if (style == GridStyle.CHECKER) {
            if (checker != null) {
                return checker;
            }
            if (this.altFill != this.fill) {
                return this;
            }
            int alt;
            if (Colors.luminance(this.fill) < 0.5F) {
                alt = Colors.brighten(this.fill, 0.12F);
            } else {
                alt = Colors.mix(this.fill, 0xFFFFFFFF, 0.6F);
            }
            if (alt == this.fill) {
                alt = this.fill ^ 0x00101010;
            }
            return new SlotStyle(this.fill, alt, this.border, this.innerShadow, this.innerHighlight, this.highlight,
                    this.bevelDark, this.bevelLight);
        }
        if (this.altFill != this.fill) {
            return new SlotStyle(this.fill, this.fill, this.border, this.innerShadow, this.innerHighlight,
                    this.highlight, this.bevelDark, this.bevelLight);
        }
        return this;
    }

    private static boolean isVeryDark(int fill) {
        return Colors.luminance(fill) < 0.18F;
    }

    /** Default top/left bevel edge: lighten near-black wells, darken lighter ones. */
    public static int deriveBevelDark(int fill) {
        return isVeryDark(fill) ? Colors.brighten(fill, 0.12F) : Colors.brighten(fill, -0.55F);
    }

    /** Default bottom/right bevel edge, softer for near-black dark wells. */
    public static int deriveBevelLight(int fill) {
        return isVeryDark(fill) ? Colors.brighten(fill, 0.38F) : Colors.brighten(fill, 0.75F);
    }
}
