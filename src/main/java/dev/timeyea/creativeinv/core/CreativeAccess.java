package dev.timeyea.creativeinv.core;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.jetbrains.annotations.Nullable;

/**
 * Reflective access to vanilla creative-screen internals used by the custom screen.
 * Names are looked up in both Mojang (dev) and SRG (production) form, so no mixin config or
 * refmap is needed.
 */
public final class CreativeAccess {
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Object PROBE_LOCK = new Object();
    private static volatile boolean probed;
    private static volatile boolean available;
    private final CreativeModeInventoryScreen screen;

    private CreativeAccess(CreativeModeInventoryScreen screen) {
        this.screen = screen;
    }

    public static CreativeAccess of(CreativeModeInventoryScreen screen) {
        return new CreativeAccess(screen);
    }

    /**
     * Checks every vanilla member the custom creative screen relies on. Stored once so a
     * mapping change falls back to the vanilla screen instead of breaking screen creation.
     */
    public static boolean probe() {
        if (probed) {
            return available;
        }
        synchronized (PROBE_LOCK) {
            if (probed) {
                return available;
            }
            boolean ok;
            try {
                selectedTab();
                field(CreativeModeInventoryScreen.class, "searchBox", "f_98510_");
                field(CreativeModeInventoryScreen.class, "destroyItemSlot", "f_98512_");
                method(CreativeModeInventoryScreen.class, "selectTab", "m_98560_", CreativeModeTab.class);
                field(EditBox.class, "displayPos", "f_94100_");
                field(EditBox.class, "highlightPos", "f_94102_");
                field(Slot.class, "x", "f_40220_");
                field(Slot.class, "y", "f_40221_");
                ok = true;
            } catch (RuntimeException e) {
                ModContext.LOGGER.warn("CreativeInv screen unavailable: creative-screen access changed", e);
                ok = false;
            }
            available = ok;
            probed = true;
            return ok;
        }
    }

    public void selectTab(CreativeModeTab tab) {
        try {
            method(CreativeModeInventoryScreen.class, "selectTab", "m_98560_", CreativeModeTab.class).invoke(this.screen, tab);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to switch creative tab", e);
        }
    }

    @Nullable
    public EditBox searchBox() {
        return (EditBox) get(this.screen, "searchBox", "f_98510_");
    }

    @Nullable
    public Slot destroySlot() {
        return (Slot) get(this.screen, "destroyItemSlot", "f_98512_");
    }

    @Nullable
    public static CreativeModeTab selectedTab() {
        return (CreativeModeTab) getStatic(CreativeModeInventoryScreen.class, "selectedTab", "f_98507_");
    }

    public static void setSlotX(Slot slot, int x) {
        set(slot, "x", "f_40220_", x);
    }

    public static void setSlotY(Slot slot, int y) {
        set(slot, "y", "f_40221_", y);
    }

    /** Horizontal scroll offset (in chars) of the vanilla EditBox text. */
    public static int editBoxDisplayPos(EditBox box) {
        return getInt(box, "displayPos", "f_94100_");
    }

    /** Selection anchor of the vanilla EditBox text. */
    public static int editBoxHighlightPos(EditBox box) {
        return getInt(box, "highlightPos", "f_94102_");
    }

    private static Field field(Class<?> owner, String official, String srg) {
        String key = owner.getName() + '#' + official;
        Field cached = FIELDS.get(key);
        if (cached != null) {
            return cached;
        }
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            for (String name : new String[]{official, srg}) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    FIELDS.putIfAbsent(key, f);
                    return f;
                } catch (NoSuchFieldException ignored) {
                } catch (RuntimeException e) {
                    ModContext.LOGGER.warn("Could not access field {} on {}: {}", name, c.getName(), e.toString());
                }
            }
        }
        throw new IllegalStateException("Missing field " + official + "/" + srg + " on " + owner.getName());
    }

    private static Method method(Class<?> owner, String official, String srg, Class<?>... params) {
        StringBuilder key = new StringBuilder(owner.getName()).append('#').append(official);
        for (Class<?> param : params) {
            key.append('(').append(param.getName()).append(')');
        }
        Method cached = METHODS.get(key.toString());
        if (cached != null) {
            return cached;
        }
        for (String name : new String[]{official, srg}) {
            try {
                Method m = owner.getDeclaredMethod(name, params);
                m.setAccessible(true);
                METHODS.putIfAbsent(key.toString(), m);
                return m;
            } catch (NoSuchMethodException ignored) {
            } catch (RuntimeException e) {
                ModContext.LOGGER.warn("Could not access method {} on {}: {}", name, owner.getName(), e.toString());
            }
        }
        throw new IllegalStateException("Missing method " + official + "/" + srg + " on " + owner.getName());
    }

    private static Object get(Object target, String official, String srg) {
        try {
            return field(target.getClass(), official, srg).get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to read " + official, e);
        }
    }

    private static Object getStatic(Class<?> owner, String official, String srg) {
        try {
            return field(owner, official, srg).get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to read " + official, e);
        }
    }

    private static void set(Object target, String official, String srg, int value) {
        try {
            field(target.getClass(), official, srg).setInt(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to write " + official, e);
        }
    }

    private static int getInt(Object target, String official, String srg) {
        try {
            return field(target.getClass(), official, srg).getInt(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to read " + official, e);
        }
    }
}
