package lootcrate.managers;

import lootcrate.objects.Crate;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Exercises the in-memory key cache of KeyRepository. The file dependency is only
 * touched by enable()/save(), which are not under test here, so it can be null.
 */
public class KeyRepositoryTest {

    private CrateRepository crateRepository;
    private KeyRepository repository;
    private Crate crate;
    private UUID player;

    @Before
    public void setUp() {
        crateRepository = new CrateRepository(null, null, null);
        repository = new KeyRepository(null, crateRepository, null);
        crate = new Crate("Test");
        crateRepository.getCache().add(crate);
        player = UUID.randomUUID();
    }

    @Test
    public void updateGivesPlayerAKey() {
        assertFalse(repository.hasKeys(player));

        repository.update(player, crate);

        assertTrue(repository.hasKeys(player));
        assertTrue(repository.contains(player, crate));
    }

    @Test
    public void updateStacksMultipleKeys() {
        repository.update(player, crate);
        repository.update(player, crate);

        assertEquals(2, repository.getCratesByUUID(player).size());
    }

    @Test
    public void removeTakesOneKeyAway() {
        repository.update(player, crate);
        repository.update(player, crate);

        repository.remove(player, crate);

        assertEquals(1, repository.getCratesByUUID(player).size());
        assertTrue(repository.contains(player, crate));

        repository.remove(player, crate);
        assertFalse(repository.contains(player, crate));
    }

    @Test
    public void removeDropsTheEntryEntirelyOnceEmpty() {
        // remove() used to leave an empty List<Integer> in the cache instead of dropping
        // the UUID entry - hasKeys() would then keep reporting true for a player who no
        // longer holds any pending key.
        repository.update(player, crate);
        repository.remove(player, crate);

        assertFalse(repository.hasKeys(player));
    }

    @Test
    public void getCratesByUUIDResolvesCratesAndSkipsUnknownIds() {
        repository.update(player, crate);
        Crate deleted = new Crate("Deleted"); // never added to the crate cache
        deleted.setId(crate.getId() + 1); // distinct id: both default to the same 0 placeholder otherwise
        repository.update(player, deleted);

        List<Crate> crates = repository.getCratesByUUID(player);
        assertEquals(1, crates.size());
        assertSame(crate, crates.get(0));
    }

    @Test
    public void unknownPlayerHasNoKeys() {
        assertFalse(repository.hasKeys(player));
        assertFalse(repository.contains(player, crate));
        assertTrue(repository.getCratesByUUID(player).isEmpty());
    }
}
