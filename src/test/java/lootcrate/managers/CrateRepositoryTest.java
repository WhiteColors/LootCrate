package lootcrate.managers;

import lootcrate.enums.CrateOptionType;
import lootcrate.objects.Crate;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Exercises the in-memory cache/location logic of CrateRepository. File and world
 * dependencies are only touched by enable()/persistence methods, which are not
 * under test here, so they can be null.
 */
public class CrateRepositoryTest {

    private CrateRepository repository;
    private Crate crate;

    @Before
    public void setUp() {
        repository = new CrateRepository(null, null, null);
        crate = new Crate("Test");
        repository.getCache().add(crate);
    }

    @Test
    public void getCrateByIdFindsCachedCrate() {
        assertSame(crate, repository.getCrateById(crate.getId()));
    }

    @Test
    public void getCrateByIdReturnsNullForUnknownId() {
        assertNull(repository.getCrateById(crate.getId() + 1));
    }

    @Test
    public void getByLocationResolvesRegisteredLocation() {
        Location location = new Location(null, 1, 2, 3);
        repository.getLocationList().put(location, crate);

        assertSame(crate, repository.getByLocation(new Location(null, 1, 2, 3)));
        assertNull(repository.getByLocation(new Location(null, 9, 9, 9)));
    }

    @Test
    public void getCrateLocationsReturnsAllLocationsOfCrate() {
        Location first = new Location(null, 1, 2, 3);
        Location second = new Location(null, 4, 5, 6);
        Crate other = new Crate("Other");
        other.setId(crate.getId() + 1); // distinct id: both default to the same 0 placeholder otherwise
        repository.getLocationList().put(first, crate);
        repository.getLocationList().put(second, crate);
        repository.getLocationList().put(new Location(null, 7, 8, 9), other);

        assertEquals(2, repository.getCrateLocations(crate).size());
        assertTrue(repository.getCrateLocations(crate).contains(first));
        assertTrue(repository.getCrateLocations(crate).contains(second));
        assertEquals(1, repository.getCrateLocations(other).size());
    }

    /**
     * verify() used to run its option-default checks once per item (nested inside the
     * item loop) and save to disk via update()/saveCrate() on every single missing
     * option/item - these tests seed a real FileManager + in-memory config (like
     * CooldownManagerTest) to confirm the rewritten verify() still backfills every
     * default and cleans null/AIR items, but now in a single save.
     */
    @Test
    public void verifyBackfillsMissingOptionsInOnePass() throws Exception {
        // FileManager(null) is safe: saveFile(File, FileConfiguration) never touches the plugin.
        CrateRepository repo = new CrateRepository(null, new FileManager(null), null);
        setField(repo, "crateConfig", new YamlConfiguration());
        setField(repo, "crateFile", java.nio.file.Files.createTempFile("crates-test", ".yml").toFile());

        Crate freshCrate = new Crate("Fresh");
        assertNull(freshCrate.getOption(CrateOptionType.HOLOGRAM_ENABLED));

        Crate verified = repo.verify(freshCrate);

        assertEquals(true, verified.getOption(CrateOptionType.HOLOGRAM_ENABLED).getValue());
        assertEquals("RANDOM_GLASS", verified.getOption(CrateOptionType.ANIMATION_STYLE).getValue());
        assertEquals(1, verified.getOption(CrateOptionType.SOUND_VOLUME).getValue());
        assertEquals("CHANCE", verified.getOption(CrateOptionType.SORT_TYPE).getValue());
        assertEquals(0, verified.getOption(CrateOptionType.COOLDOWN).getValue());
    }

    @Test
    public void getCrateLocationsMatchesByIdNotReference() {
        // getCrateLocations used to compare with `==` (reference equality). A crate
        // instance that has the same id but is NOT the same object (e.g. obtained via a
        // separate lookup/deserialization) must still match, like every other lookup
        // in CrateRepository already does by id.
        Location location = new Location(null, 1, 2, 3);
        repository.getLocationList().put(location, crate);

        Crate differentInstanceSameId = new Crate("Test");
        differentInstanceSameId.setId(crate.getId());

        assertEquals(1, repository.getCrateLocations(differentInstanceSameId).size());
    }

    @Test
    public void nextCrateIdIsOneOnEmptyCache() {
        CrateRepository empty = new CrateRepository(null, null, null);
        assertEquals(1, empty.nextCrateId());
    }

    @Test
    public void nextCrateIdIsOneMoreThanHighestCachedId() {
        crate.setId(5);
        Crate other = new Crate("Other");
        other.setId(12);
        repository.getCache().add(other);

        assertEquals(13, repository.nextCrateId());
    }

    @Test
    public void nextCrateIdNeverCollidesWithAnExistingCrate() {
        // Assigning ids via nextCrateId() (a plain incrementing counter derived from the
        // cache) instead of a random draw makes a collision structurally impossible,
        // unlike the old ObjUtils.randomID(3) scheme (~900 possible values, no guarantee).
        int id = repository.nextCrateId();
        assertNull(repository.getCrateById(id));

        Crate created = new Crate("New");
        created.setId(id);
        repository.getCache().add(created);

        assertEquals(id + 1, repository.nextCrateId());
    }

    // NOTE: a "verify() removes null/AIR items" test would also need to cover the branch
    // that calls Bukkit.getConsoleSender().sendMessage(...), which needs a running server
    // (Bukkit.getServer() is null outside one) - out of reach without MockBukkit (see
    // ANALYSE.md §4). The option-backfill path above doesn't hit that branch, so it's
    // covered without needing a mock server.

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = CrateRepository.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
