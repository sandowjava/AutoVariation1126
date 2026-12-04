package pkgVariationModule;

import com.csurf.core.NameRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for {@link NameRegistry}: unique-name leasing, the
 * ownership-checked release, and lookup.
 */
class NameRegistryTest {

    @Test
    void registerUniqueNames() {
        NameRegistry<String> registry = new NameRegistry<>();
        assertTrue(registry.tryRegister("picA", "sessionA"));
        assertTrue(registry.isNameInUse("picA"));
        assertEquals("sessionA", registry.get("picA"));
        assertFalse(registry.isNameInUse("picB"));
        assertNull(registry.get("picB"));
    }

    @Test
    void duplicateNameRejected() {
        NameRegistry<String> registry = new NameRegistry<>();
        assertTrue(registry.tryRegister("picA", "sessionA"));
        assertFalse(registry.tryRegister("picA", "sessionB"));
        // The failed second registration must not disturb the lease.
        assertEquals("sessionA", registry.get("picA"));
    }

    @Test
    void deregisterReleasesOnlyOwnLease() {
        NameRegistry<String> registry = new NameRegistry<>();
        registry.tryRegister("picA", "sessionA");
        // A release for a different instance must not evict the lease.
        registry.deregister("picA", "sessionB");
        assertTrue(registry.isNameInUse("picA"));
        // The real owner releases; the name is reusable.
        registry.deregister("picA", "sessionA");
        assertFalse(registry.isNameInUse("picA"));
        assertTrue(registry.tryRegister("picA", "sessionC"));
    }

    @Test
    void rejectsNullAndBlank() {
        NameRegistry<String> registry = new NameRegistry<>();
        assertThrows(IllegalArgumentException.class,
                () -> registry.tryRegister(null, "sessionA"));
        assertThrows(IllegalArgumentException.class,
                () -> registry.tryRegister("  ", "sessionA"));
        assertThrows(IllegalArgumentException.class,
                () -> registry.tryRegister("picA", null));
        // deregister is lenient — null args are a no-op.
        registry.deregister(null, "sessionA");
        registry.deregister("picA", null);
    }
} // end class NameRegistryTest
