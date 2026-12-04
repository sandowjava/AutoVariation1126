package com.csurf.core;

import java.util.concurrent.ConcurrentHashMap;

/**
 * A name-keyed lease registry for tracking the open instances of some
 * particular type — e.g. the SmartPic usage sessions keyed by SmartPic
 * name, or open MonotriWorkFrame windows keyed by document name.
 *
 * <p>Each owner keeps its own registry instance (typically a
 * {@code private static final} field) so different instance types never
 * share a namespace: {@code new NameRegistry<SmartPicTopUIController>()}
 * tracks SmartPic sessions, {@code new NameRegistry<MonotriWorkFrame>()}
 * tracks Monotri windows, and so on.
 *
 * <p>Owners register the instance when it becomes active and deregister
 * it when it is released (e.g. on window-closed). {@link #tryRegister}
 * enforces name uniqueness atomically, so a name can never be leased to
 * two instances at once. Thread-safe.
 *
 * @param <V> the registered instance type
 */
public class NameRegistry<V> {

    /** Live leases: name → instance. */
    private final ConcurrentHashMap<String, V> byName = new ConcurrentHashMap<>();

    /**
     * Leases {@code name} to {@code instance} — atomically, so racing
     * registrations cannot both succeed.
     *
     * @param name     the lease key (rejected if null/blank)
     * @param instance the instance the name leases to
     * @return true if the name was free and is now leased; false if the
     *         name was already in use (nothing is changed)
     */
    public boolean tryRegister(String name, V instance) {
        if (name == null || name.isBlank() || instance == null) {
            throw new IllegalArgumentException("name and instance are required");
        }
        return byName.putIfAbsent(name, instance) == null;
    }

    /**
     * Releases the lease only if it currently belongs to {@code instance},
     * so a stale release cannot evict a newer same-named instance.
     */
    public void deregister(String name, V instance) {
        if (name == null || instance == null) {
            return;
        }
        byName.remove(name, instance);
    }

    /** True if {@code name} is currently leased to an instance. */
    public boolean isNameInUse(String name) {
        return name != null && byName.containsKey(name);
    }

    /** The instance {@code name} is leased to, or null. */
    public V get(String name) {
        return byName.get(name);
    }
} // end class NameRegistry
