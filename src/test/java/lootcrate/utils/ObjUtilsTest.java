package lootcrate.utils;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class ObjUtilsTest {

    @Test
    public void randomIDStaysWithinDeclaredDigitRange() {
        // length 3 must produce a genuine 3-digit number (100-999), not e.g. 0-999 -
        // this is also the collision surface documented in CrateRepository.assignUniqueId:
        // only 900 possible values for crate ids.
        for (int i = 0; i < 200; i++) {
            int id = ObjUtils.randomID(3);
            assertTrue("id " + id + " out of [100,999]", id >= 100 && id <= 999);
        }
    }

    @Test
    public void randomIDLength5StaysWithinRange() {
        for (int i = 0; i < 200; i++) {
            int id = ObjUtils.randomID(5);
            assertTrue("id " + id + " out of [10000,99999]", id >= 10000 && id <= 99999);
        }
    }
}
