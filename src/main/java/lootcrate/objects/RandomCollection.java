package lootcrate.objects;

import java.util.Map;
import java.util.NavigableMap;
import java.util.Random;
import java.util.TreeMap;

public class RandomCollection<E> {
    private final NavigableMap<Double, CrateItem> map = new TreeMap<Double, CrateItem>();
    private final Random random;
    private double total = 0;

    public RandomCollection() {
        this(new Random());
    }

    public RandomCollection(Random random) {
        this.random = random;
    }

    public RandomCollection<E> add(double weight, CrateItem item) {
        if (weight <= 0)
            return this;
        total += weight;
        map.put(total, item);
        return this;
    }

    /**
     * Returns a random item weighted by the added chances, or null if no item
     * with a positive weight was ever added (e.g. an empty or all-zero-chance crate).
     */
    public CrateItem next() {
        if (map.isEmpty()) return null;
        double value = random.nextDouble() * total;
        Map.Entry<Double, CrateItem> entry = map.higherEntry(value);
        return entry != null ? entry.getValue() : map.lastEntry().getValue();
    }
}
