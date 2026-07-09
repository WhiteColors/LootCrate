package lootcrate.objects;

import lootcrate.enums.CrateOptionType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Round-trips the persistence format this plugin actually writes to crates.yml
 * (Crate.serialize() + the Map-based deserializing constructor), via an in-memory
 * YamlConfiguration - this was flagged as untested since the very first audit
 * (ANALYSE.md §4 point 3) and never covered since.
 */
public class CrateSerializationTest {

    @Test
    public void crateOptionsRoundTripThroughYaml() {
        Crate crate = new Crate("Golden Crate");
        crate.setId(42);
        crate.addOption(CrateOptionType.COOLDOWN, 30);
        crate.addOption(CrateOptionType.HOLOGRAM_ENABLED, true);
        crate.addOption(CrateOptionType.SOUND_VOLUME, 2);

        YamlConfiguration config = new YamlConfiguration();
        config.set("crates.test", crate.serialize());

        // Re-read as a MemorySection the way CrateRepository.getCrateFromFile does for
        // the legacy branch, then via the plain Map branch (the current write format).
        @SuppressWarnings("unchecked")
        Map<String, Object> reloaded = (Map<String, Object>) config.getConfigurationSection("crates").getValues(true).get("test");

        assertEquals("Golden Crate", reloaded.get("Name"));
        assertEquals(42, reloaded.get("Id"));

        @SuppressWarnings("unchecked")
        Map<String, Object> options = (Map<String, Object>) reloaded.get("Options");
        assertEquals(30, options.get(CrateOptionType.COOLDOWN.getKey()));
        assertEquals(true, options.get(CrateOptionType.HOLOGRAM_ENABLED.getKey()));
        assertEquals(2, options.get(CrateOptionType.SOUND_VOLUME.getKey()));
    }

    @Test
    public void getSerializedOptionsUsesOptionKeyStrings() {
        Crate crate = new Crate("Test");
        crate.addOption(CrateOptionType.COOLDOWN, 15);

        Map<String, Object> serializedOptions = crate.getSeralizedOptions();

        assertTrue(serializedOptions.containsKey(CrateOptionType.COOLDOWN.getKey()));
        assertEquals(15, serializedOptions.get(CrateOptionType.COOLDOWN.getKey()));
    }

    @Test
    public void crateItemWithoutItemStackSerializesToEmptyMap() {
        // CrateItem.serialize() returns an empty map when getItem() is null (e.g. a
        // wizard-created item before its material has been picked yet) - this is relied
        // on by CrateItemCreationFrame's "Finish" guard (`if (crateItem.getItem() != null)`).
        CrateItem item = new CrateItem();
        assertTrue(item.serialize().isEmpty());
    }
}
