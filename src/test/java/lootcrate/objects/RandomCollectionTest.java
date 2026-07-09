package lootcrate.objects;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class RandomCollectionTest {

    /** Random stub returning a fixed value so the weighted pick is deterministic. */
    private static Random fixed(double value) {
        return new Random() {
            @Override
            public double nextDouble() {
                return value;
            }
        };
    }

    @Test
    public void singleItemIsAlwaysPicked() {
        CrateItem item = new CrateItem();
        RandomCollection<CrateItem> collection = new RandomCollection<>(new Random(1234));
        collection.add(5.0, item);

        for (int i = 0; i < 50; i++)
            assertSame(item, collection.next());
    }

    @Test
    public void zeroOrNegativeWeightIsIgnored() {
        CrateItem valid = new CrateItem();
        CrateItem ignored = new CrateItem();
        RandomCollection<CrateItem> collection = new RandomCollection<>(new Random(1234));
        collection.add(0.0, ignored);
        collection.add(-3.0, ignored);
        collection.add(1.0, valid);

        for (int i = 0; i < 50; i++)
            assertSame(valid, collection.next());
    }

    @Test
    public void pickFollowsCumulativeWeights() {
        CrateItem first = new CrateItem();
        CrateItem second = new CrateItem();

        // weights 1.0 + 2.0 => total 3.0; value < 1.0 picks first, value >= 1.0 picks second
        RandomCollection<CrateItem> low = new RandomCollection<>(fixed(0.1));
        low.add(1.0, first).add(2.0, second);
        assertSame(first, low.next()); // 0.1 * 3.0 = 0.3 -> first bucket

        RandomCollection<CrateItem> high = new RandomCollection<>(fixed(0.9));
        high.add(1.0, first).add(2.0, second);
        assertSame(second, high.next()); // 0.9 * 3.0 = 2.7 -> second bucket
    }

    @Test
    public void nextReturnsNullWhenEmpty() {
        // A crate with no items, or where every item has chance <= 0, must not crash
        // the opening flow (was a NullPointerException before this was fixed).
        assertNull(new RandomCollection<CrateItem>().next());
    }

    @Test
    public void nextReturnsNullWhenAllWeightsIgnored() {
        RandomCollection<CrateItem> collection = new RandomCollection<>();
        collection.add(0.0, new CrateItem());
        collection.add(-1.0, new CrateItem());
        assertNull(collection.next());
    }

    @Test
    public void nextNeverThrowsWhenRandomRoundsToExactlyTotal() {
        // random.nextDouble() can return a value whose product with total lands
        // exactly on (or past, due to floating point) the highest key, where
        // higherEntry() legitimately returns null - next() must still resolve
        // to the last bucket instead of throwing.
        CrateItem item = new CrateItem();
        RandomCollection<CrateItem> collection = new RandomCollection<>(fixed(1.0));
        collection.add(5.0, item);
        assertSame(item, collection.next());
    }
}
