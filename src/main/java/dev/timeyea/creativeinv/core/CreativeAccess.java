package dev.timeyea.creativeinv.core;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    private final CreativeModeInventoryScreen screen;

    private CreativeAccess(CreativeModeInventoryScreen screen) {
        this.screen = screen;
    }

    public static CreativeAccess of(CreativeModeInventoryScreen screen) {
        return new CreativeAccess(screen);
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
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            for (String name : new String[]{official, srg}) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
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
        for (String name : new String[]{official, srg}) {
            try {
                Method m = owner.getDeclaredMethod(name, params);
                m.setAccessible(true);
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
