package poorcatgirl.fv.host.extension;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import poorcatgirl.fv.host.event.api.EventTarget;
import poorcatgirl.fv.host.gui.Module;

/**
 * Entry point of a meowtils extension: one instance per extension, registered
 * into the host client together with its event listeners.
 *
 * <p>The original loader lives outside this archive, so this class doubles as the
 * registry the extension talks to. Modules and listeners registered here are
 * kept in process-wide lists and dispatched by {@link Bus}.
 */
public class Extension extends Module {
    private static final List<Module> MODULES = new CopyOnWriteArrayList<Module>();
    private static final List<Object> LISTENERS = new CopyOnWriteArrayList<Object>();

    private final String displayName;
    private final String shortName;

    public Extension(String displayName, String shortName) {
        super(shortName == null ? displayName : shortName.toLowerCase(java.util.Locale.ROOT),
                displayName,
                displayName);
        this.displayName = displayName;
        this.shortName = shortName;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getShortName() {
        return this.shortName;
    }

    /** Registers an extension module so it shows up in the host module list. */
    public static void registerModule(Module module) {
        if (module != null && !MODULES.contains(module)) {
            MODULES.add(module);
        }
    }

    /** Registers an object whose {@code @EventTarget} methods should receive events. */
    public static void registerEvent(Object listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static List<Module> modules() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<Object> listeners() {
        return Collections.unmodifiableList(LISTENERS);
    }

    /** Listener methods of {@code listener} whose single parameter accepts {@code event}. */
    static List<Method> targetsFor(Object listener, Class<?> eventClass) {
        List<Method> found = new ArrayList<Method>();
        for (Method m : listener.getClass().getDeclaredMethods()) {
            if (!m.isAnnotationPresent(EventTarget.class)) {
                continue;
            }
            Class<?>[] params = m.getParameterTypes();
            if (params.length != 1 || !params[0].isAssignableFrom(eventClass)) {
                continue;
            }
            if (!m.isAccessible()) {
                try {
                    m.setAccessible(true);
                } catch (RuntimeException ignored) {
                }
            }
            found.add(m);
        }
        return found;
    }
}
