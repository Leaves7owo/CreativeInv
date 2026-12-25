package dev.timeyea.creativeinv.client;

import java.util.List;
import java.util.Locale;

/**
 * Pure policy for the creative inventory screen choice. No Minecraft types are
 * referenced here so the rules are trivial to unit test and to reuse from the
 * config, the routing layer and the UIs.
 */
public final class CreativeScreenPolicy {
    public static final String CREATIVEINV = "creativeinv";
    public static final String VANILLA = "vanilla";
    public static final List<String> MODES = List.of(CREATIVEINV, VANILLA);

    private CreativeScreenPolicy() {
    }

    /** Normalizes a stored mode id; anything unknown (including the legacy "slate") falls back to CreativeInv. */
    public static String normalize(String id) {
        if (id != null && VANILLA.equals(id.trim().toLowerCase(Locale.ROOT))) {
            return VANILLA;
        }
        return CREATIVEINV;
    }

    /** True when the CreativeInv creative screen should replace the vanilla one. */
    public static boolean creativeInvEnabled(String id) {
        return CREATIVEINV.equals(normalize(id));
    }
}
