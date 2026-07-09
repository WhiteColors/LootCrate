package lootcrate.managers;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * UpdateManager.isNewer compares "x.y.z" version strings segment by segment.
 * Before this fix, versions were compared by concatenating all digits
 * ("0.11.7" -> 117, "1.0" -> 10), so a genuine major update ("1.0") looked
 * older than the current version.
 */
public class UpdateManagerTest {

    @Test
    public void higherMajorVersionIsNewerEvenWithFewerDigits() {
        assertTrue(UpdateManager.isNewer("1.0", "0.11.7"));
    }

    @Test
    public void lowerVersionIsNotNewer() {
        assertFalse(UpdateManager.isNewer("0.9", "0.11.7"));
    }

    @Test
    public void identicalVersionsAreNotNewer() {
        assertFalse(UpdateManager.isNewer("0.11.7", "0.11.7"));
    }

    @Test
    public void patchBumpIsNewer() {
        assertTrue(UpdateManager.isNewer("0.11.8", "0.11.7"));
    }

    @Test
    public void shorterVersionStringMissingSegmentsDefaultsToZero() {
        assertTrue(UpdateManager.isNewer("0.12", "0.11.7"));
        assertFalse(UpdateManager.isNewer("0.11", "0.11.7"));
    }
}
