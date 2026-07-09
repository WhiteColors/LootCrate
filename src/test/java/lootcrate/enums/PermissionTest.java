package lootcrate.enums;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PermissionTest {

    @Test
    public void everyPermissionHasANonEmptyKey() {
        for (Permission permission : Permission.values()) {
            assertNotNull(permission.name(), permission.getKey());
            assertFalse(permission.name(), permission.getKey().isEmpty());
        }
    }

    @Test
    public void permissionKeysAreUnique() {
        Set<String> seen = new HashSet<>();
        for (Permission permission : Permission.values())
            assertTrue("duplicate key: " + permission.getKey(), seen.add(permission.getKey()));
    }

    @Test
    public void everyPermissionKeyUsesThePluginNamespace() {
        for (Permission permission : Permission.values())
            assertTrue(permission.name() + " has key " + permission.getKey(),
                    permission.getKey().startsWith("lootcrate."));
    }
}
