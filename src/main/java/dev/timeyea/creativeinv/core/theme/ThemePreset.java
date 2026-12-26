package dev.timeyea.creativeinv.core.theme;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Built-in theme presets: a palette plus the chrome skin the theme draws with.
 *
 * <p>Modern presets use the rounded/translucent {@link Skin#DARK} chrome with their
 * own palette (some of them are light). {@link #VANILLA} is "Classic Gray": the
 * vanilla-style chrome - flat, square {@link Skin#VANILLA}
 * panels in the classic gray GUI colours. {@link #CLASSIC_DARK} is the dark
 * variant of that classic chrome, using the dark-mode bevel colours while
 * keeping square corners and the classic inset slot. {@link #PARCHMENT} is a warm paper
 * modern theme whose frame colours follow the light bevel, dark outer line and
 * paper body of the Lithos resource pack, while its wells stay deliberately
 * deeper than the paper so item silhouettes remain clear. The item-well look is
 * a separate axis ({@link GridStyle}); select {@link GridStyle#BEVEL} for the
 * classic inset slot.</p>
 */
public enum ThemePreset {
    PORCELAIN("porcelain", Skin.DARK, false, false),
    INK("ink", Skin.DARK, false, false),
    ROSE("rose", Skin.DARK, false, false),
    MIDNIGHT("midnight", Skin.DARK, false, false),
    OBSIDIAN("obsidian", Skin.DARK, false, false),
    JADE("jade", Skin.DARK, false, false),
    NEON("neon", Skin.DARK, false, false),
    WINE("wine", Skin.DARK, false, false),
    PARCHMENT("parchment", Skin.DARK, false, false),
    VANILLA("vanilla", Skin.VANILLA, false, false),
    CLASSIC_DARK("classic_dark", Skin.VANILLA, false, false);

    private static final List<String> IDS = buildIds();

    private final String id;
    private final Skin skin;
    private final boolean translucent;
    private final boolean textShadow;

    ThemePreset(String id, Skin skin, boolean translucent, boolean textShadow) {
        this.id = id;
        this.skin = skin;
        this.translucent = translucent;
        this.textShadow = textShadow;
    }

    private static List<String> buildIds() {
        List<String> ids = new ArrayList<>();
        for (ThemePreset preset : values()) {
            ids.add(preset.id);
        }
        return List.copyOf(ids);
    }

    public String id() {
        return this.id;
    }

    public Skin skin() {
        return this.skin;
    }

    /** Whether this preset may use translucent panels (when enabled in the core config). */
    public boolean translucent() {
        return this.translucent;
    }

    /**
     * Whether text is drawn with the drop shadow. This belongs to the typography
     * layer and is independent of the chrome skin: every built-in preset draws
     * flat, shadowless text for a clean and comfortable look.
     */
    public boolean textShadow() {
        return this.textShadow;
    }

    public static List<String> ids() {
        return IDS;
    }

    public static String normalize(@Nullable String id) {
        if (id != null) {
            String lower = id.trim().toLowerCase(Locale.ROOT);
            // "graphite" and its even older id "slate" were the previous dark default;
            // migrate them to Classic Dark instead of dropping the user's dark look.
            if ("graphite".equals(lower) || "slate".equals(lower)) {
                return ThemePreset.CLASSIC_DARK.id;
            }
            if (IDS.contains(lower)) {
                return lower;
            }
        }
        return ThemePreset.VANILLA.id;
    }

    public static ThemePreset byId(@Nullable String id) {
        String normalized = normalize(id);
        for (ThemePreset preset : values()) {
            if (preset.id.equals(normalized)) {
                return preset;
            }
        }
        return ThemePreset.VANILLA;
    }

    /**
     * Palette for this preset. Every built-in preset has a fixed palette tuned
     * for readable text and clear item slots; {@code configuredAccent} is kept
     * for source compatibility.
     */
    public Palette palette(int configuredAccent) {
        return switch (this) {
            case PORCELAIN -> of(
                    "F3F4F6", "E9EBEF", "FFFFFF", "F0F2F5", "DFE4EB",
                    "D5DAE1", "8C97A6", "161B22", "4B5563", "606B7A",
                    "2563EB", "B42318", "067647", "B54708", 0x99000000, 0x66000000);
            case INK -> of(
                    "F5F0E6", "EAE2D2", "FFFDF7", "F2EBDD", "E4D9C5",
                    "D6CBB8", "A0937C", "2B2622", "5A5147", "6E6355",
                    "A93B2F", "9F1D1D", "3F6F3F", "9A6700", 0x99000000, 0x66000000);
            case ROSE -> of(
                    "FFF5F7", "F9E8EC", "FFFFFF", "FBEEF1", "F3D9E0",
                    "EDCED7", "C48A9D", "2D1E22", "6B5058", "7E6269",
                    "BE185D", "B42318", "067647", "B54708", 0x99000000, 0x66000000);
            case MIDNIGHT -> of(
                    "0B1220", "111B2E", "162033", "1D2A42", "24344F",
                    "24324A", "3B4F70", "E6EDF7", "9FB0C6", "7C8DA4",
                    "2563EB", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case OBSIDIAN -> of(
                    "0A0A0B", "131316", "1A1A1E", "232329", "2C2C34",
                    "2A2A2E", "4A4A52", "F4F4F5", "B6B6BE", "8E8E98",
                    "D4AF37", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case JADE -> of(
                    "0D1B17", "13261F", "173128", "1F3F33", "274C3E",
                    "1F3B31", "3A6B57", "E8F3EE", "A8C4B8", "86A69A",
                    "34D399", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case NEON -> of(
                    "120E1F", "1B1530", "231A3D", "2D2350", "382B64",
                    "3A2C5E", "614BA6", "F1ECFF", "B9ABDC", "9483BF",
                    "C084FC", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case WINE -> of(
                    "140D0E", "1F1416", "2A171A", "352025", "40262C",
                    "4A2A2E", "74494E", "F5E9E4", "C9B1A8", "A88C84",
                    "C9A227", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case PARCHMENT -> of(
                    "C7A78B", "B79679", "D2B398", "DBC0A6", "E6D2BA",
                    "D8BCA6", "575055", "2E241B", "3A2C20", "5A4838",
                    "7A4E26", "631608", "1B3418", "4A2902", 0xB3000000, 0x66000000);
            case CLASSIC_DARK -> of(
                    "4F4F4F", "383838", "383838", "474747", "4F4F4F",
                    "666666", "161616", "FFFFFF", "D8D8D8", "B0B0B0",
                    "7FB356", "F87171", "34D399", "FBBF24", 0xB3000000, 0x66000000);
            case VANILLA -> of(
                    "C6C6C6", "B0B0B0", "B8B8B8", "CACACA", "E0E0E0",
                    "8B8B8B", "373737", "303030", "464646", "525252",
                    "3F6B23", "9F1D1D", "2F6F2F", "8A5A00", 0xB3000000, 0x66000000);
        };
    }

    private static Palette of(
            String bg, String bg2, String surface, String surfaceHover, String surfaceActive,
            String border, String borderStrong, String text, String textMuted, String textDim,
            String accent, String danger, String success, String warning, int overlay, int shadow) {
        int a = hex(accent);
        return new Palette(
                hex(bg), hex(bg2), hex(surface), hex(surfaceHover), hex(surfaceActive),
                hex(border), hex(borderStrong), hex(text), hex(textMuted), hex(textDim),
                a, Colors.hover(a), Colors.readableOn(a),
                hex(danger), hex(success), hex(warning), overlay, shadow);
    }

    /**
     * Container/slot layer for this preset: every colour a grid style can draw with.
     * Light modern presets (Porcelain, Ink Paper, Rose) get a muted light well, dark
     * presets use their own theme surface and border so each theme's wells stay
     * coherent with its palette, Parchment uses Lithos-style warm frame colours on
     * the panel and deliberately deeper warm wells so white item counts stay
     * legible, and Classic Gray derives its classic gray well from its panel colour.
     * The returned layer is single-colour;
     * {@link #checkerStyle} supplies the explicit checkerboard pair.
     */
    public SlotStyle slotStyle(Palette palette, Palette container) {
        return switch (this) {
            case PORCELAIN -> lightSlot(palette, "D3DAE4", "A4B0BF");
            case INK -> lightSlot(palette, "DCD0B8", "AA9A7D");
            case ROSE -> lightSlot(palette, "EACFD8", "C79CAE");
            case PARCHMENT -> parchmentSlot(palette);
            case VANILLA -> vanillaSlot(palette);
            case CLASSIC_DARK -> classicDarkSlot(palette);
            default -> darkSlot(palette);
        };
    }

    /**
     * Theme-supplied checkerboard layer: the two square colours of a checkerboard
     * grid for this preset. Grid styles never derive these from the chrome palette
     * themselves.
     */
    public SlotStyle checkerStyle(Palette palette, Palette container) {
        SlotStyle base = slotStyle(palette, container);
        int fill = base.fill();
        int alt;
        if (Colors.luminance(fill) < 0.5F) {
            if (Colors.luminance(palette.bg()) < 0.5F) {
                // Dark themes alternate two clearly distinct dark surfaces rather
                // than near-black with a barely lighter black.
                fill = palette.surface();
                alt = Colors.brighten(palette.surfaceActive(), 0.06F);
            } else {
                alt = Colors.brighten(fill, 0.12F);
            }
        } else {
            // Light wells alternate toward the theme background instead of darkening,
            // so a tinted theme (Rose, Ink Paper) stays airy rather than muddy.
            alt = Colors.mix(fill, palette.bg(), 0.6F);
        }
        if (alt == fill) {
            alt = fill ^ 0x00101010;
        }
        return new SlotStyle(fill, alt, base.border(), base.innerShadow(), base.innerHighlight(),
                base.highlight(), base.bevelDark(), base.bevelLight());
    }

    private static SlotStyle lightSlot(Palette palette, String fillHex, String borderHex) {
        int fill = hex(fillHex);
        return new SlotStyle(fill, fill, hex(borderHex),
                Colors.withAlpha(0, 56), Colors.withAlpha(0xFFFFFF, 140),
                Colors.withAlpha(palette.accent(), 72),
                SlotStyle.deriveBevelDark(fill), SlotStyle.deriveBevelLight(fill));
    }

    private static SlotStyle vanillaSlot(Palette palette) {
        int fill = Colors.brighten(palette.bg(), -0.32F);
        return new SlotStyle(fill, fill, Colors.withAlpha(palette.borderStrong(), 208),
                Colors.withAlpha(0, 72), Colors.withAlpha(0xFFFFFF, 10), 0x80FFFFFF,
                SlotStyle.deriveBevelDark(fill), SlotStyle.deriveBevelLight(fill));
    }

    private static SlotStyle classicDarkSlot(Palette palette) {
        int fill = hex("383838");
        return new SlotStyle(fill, fill, Colors.withAlpha(hex("161616"), 208),
                Colors.withAlpha(0, 72), Colors.withAlpha(hex("666666"), 140), 0x80FFFFFF,
                hex("161616"), hex("666666"));
    }

    private static SlotStyle parchmentSlot(Palette palette) {
        int fill = hex("8A6E58");
        return new SlotStyle(fill, fill, hex("6A4B33"),
                Colors.withAlpha(0x4E3524, 120), Colors.withAlpha(0xD8BCA6, 150),
                Colors.withAlpha(palette.accent(), 96),
                hex("5E4130"), hex("D8BCA6"));
    }

    private static SlotStyle darkSlot(Palette palette) {
        int fill = palette.surface();
        return new SlotStyle(fill, fill, Colors.withAlpha(palette.borderStrong(), 208),
                Colors.withAlpha(0, 72), Colors.withAlpha(0xFFFFFF, 10), 0x80FFFFFF,
                SlotStyle.deriveBevelDark(fill), SlotStyle.deriveBevelLight(fill));
    }

    private static int hex(String value) {
        return Colors.fromHex(value, 0xFF000000);
    }
}
