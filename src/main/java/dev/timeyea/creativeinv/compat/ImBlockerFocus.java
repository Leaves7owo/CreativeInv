package dev.timeyea.creativeinv.compat;

import dev.timeyea.creativeinv.core.ModContext;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * Optional IMBlocker bridge for CreativeInv's self-drawn text fields.
 *
 * <p>IMBlocker 5.6.3 only learns about focus from vanilla {@code EditBox} mixins. Our custom
 * popups keep their own text state, so they are invisible to it and the IME stays disabled.
 * This class builds a small proxy for IMBlocker's {@code MinecraftFocusableWidget} interface
 * through reflection; IMBlocker remains a completely optional runtime companion and no class
 * from it is linked when the mod is absent.</p>
 */
public final class ImBlockerFocus {
    private static final String MI_GUI = "io.github.reserveword.imblocker.common.gui.";
    private static final String MI_COMMON = "io.github.reserveword.imblocker.common.";
    private static final Api API = Api.load();
    private static volatile boolean warned;

    private ImBlockerFocus() {
    }

    /** Runtime state of one CreativeInv text input, in GUI-scaled coordinates. */
    public interface Target {
        boolean isRenderable();

        double x();

        double y();

        double width();

        double height();

        double caretX();

        double caretY();

        int fontHeight();
    }

    /**
     * One IMBlocker focus registration. All methods are safe to call when IMBlocker is absent.
     */
    public static final class Handle {
        private final Object proxy;
        private boolean requested;

        private Handle(Object proxy) {
            this.proxy = proxy;
        }

        public void sync(boolean active) {
            if (active) {
                this.request();
            } else {
                this.blur();
            }
        }

        public void request() {
            if (this.proxy == null || this.requested) {
                return;
            }
            try {
                API.requestFocus.invoke(API.container, this.proxy);
                this.requested = true;
            } catch (Throwable t) {
                warn(t);
            }
        }

        public void blur() {
            if (this.proxy == null || !this.requested) {
                return;
            }
            this.requested = false;
            try {
                API.removeFocus.invoke(API.container, this.proxy);
            } catch (Throwable t) {
                warn(t);
            }
        }

        public void caretMoved() {
            if (this.proxy == null || !this.requested) {
                return;
            }
            try {
                API.updateCaret.invoke(null);
            } catch (Throwable t) {
                warn(t);
            }
        }

        public boolean isRequested() {
            return this.requested;
        }
    }

    public static Handle attach(Target target) {
        if (API == null) {
            return new Handle(null);
        }
        try {
            ClassLoader loader = API.widgetInterface.getClassLoader();
            if (loader == null) {
                loader = ImBlockerFocus.class.getClassLoader();
            }
            Object proxy = Proxy.newProxyInstance(
                    loader,
                    new Class<?>[]{API.widgetInterface},
                    new Handler(API, target));
            return new Handle(proxy);
        } catch (Throwable t) {
            warn(t);
            return new Handle(null);
        }
    }

    private static void warn(Throwable t) {
        if (!warned) {
            warned = true;
            ModContext.LOGGER.warn("[CreativeInv] IMBlocker focus bridge unavailable: {}", t.toString());
        }
    }

    private static final class Handler implements InvocationHandler {
        private final Api api;
        private final Target target;

        private Handler(Api api, Target target) {
            this.api = api;
            this.target = target;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "CreativeInvImBlockerFocus";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == (args != null && args.length > 0 ? args[0] : null);
                    default -> null;
                };
            }
            switch (method.getName()) {
                case "isRenderable":
                    return this.target.isRenderable();
                case "getBoundsAbs": {
                    double scale = this.guiScale(proxy);
                    return this.api.rectangle.newInstance(
                            scale, this.target.x(), this.target.y(), this.target.width(), this.target.height());
                }
                case "getCaretPos": {
                    double scale = this.guiScale(proxy);
                    return this.api.point.newInstance(
                            scale, this.target.caretX(), this.target.caretY());
                }
                case "getFontHeight":
                    return this.target.fontHeight();
                default:
                    break;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException("Unsupported IMBlocker focus method: " + method);
        }

        private double guiScale(Object proxy) throws Throwable {
            try {
                return ((Number)this.api.guiScale.invoke(proxy)).doubleValue();
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
    }

    private static final class Api {
        private final Class<?> widgetInterface;
        private final Object container;
        private final Method requestFocus;
        private final Method removeFocus;
        private final Method updateCaret;
        private final Constructor<?> rectangle;
        private final Constructor<?> point;
        private final Method guiScale;

        private Api(
                Class<?> widgetInterface,
                Object container,
                Method requestFocus,
                Method removeFocus,
                Method updateCaret,
                Constructor<?> rectangle,
                Constructor<?> point,
                Method guiScale) {
            this.widgetInterface = widgetInterface;
            this.container = container;
            this.requestFocus = requestFocus;
            this.removeFocus = removeFocus;
            this.updateCaret = updateCaret;
            this.rectangle = rectangle;
            this.point = point;
            this.guiScale = guiScale;
        }

        private static Api load() {
            for (ClassLoader loader : candidateLoaders()) {
                try {
                    Class<?> widget = Class.forName(MI_GUI + "MinecraftFocusableWidget", false, loader);
                    ClassLoader targetLoader = widget.getClassLoader();
                    if (targetLoader == null) {
                        targetLoader = loader;
                    }
                    Class<?> focusableWidget = Class.forName(MI_GUI + "FocusableWidget", false, targetLoader);
                    Class<?> focusContainer = Class.forName(MI_GUI + "FocusContainer", false, targetLoader);
                    Field minecraft = focusContainer.getField("MINECRAFT");
                    Object container = minecraft.get(null);
                    Method requestFocus = focusContainer.getMethod("requestFocus", focusableWidget);
                    Method removeFocus = focusContainer.getMethod("removeFocus", focusableWidget);
                    Class<?> imManager = Class.forName(MI_COMMON + "IMManager", false, targetLoader);
                    Method updateCaret = imManager.getMethod("updateCaretPosition");
                    Class<?> rectangle = Class.forName(MI_GUI + "Rectangle", false, targetLoader);
                    Constructor<?> rectangleCtor = rectangle.getConstructor(
                            double.class, double.class, double.class, double.class, double.class);
                    Class<?> point = Class.forName(MI_GUI + "Point", false, targetLoader);
                    Constructor<?> pointCtor = point.getConstructor(double.class, double.class, double.class);
                    Method guiScale = widget.getMethod("getGuiScale");
                    return new Api(
                            widget, container, requestFocus, removeFocus, updateCaret,
                            rectangleCtor, pointCtor, guiScale);
                } catch (ClassNotFoundException e) {
                    // This loader cannot see IMBlocker; try the next candidate silently.
                } catch (Throwable t) {
                    warn(t);
                }
            }
            return null;
        }

        private static List<ClassLoader> candidateLoaders() {
            List<ClassLoader> loaders = new ArrayList<>(3);
            addLoader(loaders, ImBlockerFocus.class.getClassLoader());
            addLoader(loaders, Thread.currentThread().getContextClassLoader());
            addLoader(loaders, ClassLoader.getSystemClassLoader());
            return loaders;
        }

        private static void addLoader(List<ClassLoader> loaders, ClassLoader loader) {
            if (loader != null && !loaders.contains(loader)) {
                loaders.add(loader);
            }
        }
    }
}
