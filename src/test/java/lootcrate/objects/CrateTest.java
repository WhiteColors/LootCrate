package lootcrate.objects;

import lootcrate.enums.CrateOptionType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class CrateTest {

    @Test
    public void nameConstructorInitializesEmptyCrate() {
        Crate crate = new Crate("Test");

        assertEquals("Test", crate.getName());
        assertTrue(crate.getItems().isEmpty());
        assertTrue(crate.getOptions().isEmpty());
        assertNull(crate.getKey());
        // id is no longer randomly assigned at construction: CrateRepository.nextCrateId()
        // (a strictly-incrementing counter) now assigns the real id right after
        // construction, so a freshly-built Crate starts at the unset placeholder 0.
        assertEquals(0, crate.getId());
    }

    @Test
    public void addGetRemoveItem() {
        Crate crate = new Crate("Test");
        CrateItem item = new CrateItem();
        crate.addItem(item);

        assertSame(item, crate.getItem(item.getId()));
        assertEquals(1, crate.getItems().size());

        crate.removeItem(item);
        assertNull(crate.getItem(item.getId()));
        assertTrue(crate.getItems().isEmpty());
    }

    @Test
    public void getItemReturnsNullForUnknownId() {
        assertNull(new Crate("Test").getItem(999999));
    }

    @Test
    public void replaceItemSwapsItemWithSameId() {
        Crate crate = new Crate("Test");
        CrateItem item = new CrateItem();
        crate.addItem(item);

        CrateItem replacement = new CrateItem();
        replacement.setId(item.getId());
        assertTrue(crate.replaceItem(replacement));
        assertEquals(1, crate.getItems().size());
        assertSame(replacement, crate.getItem(item.getId()));
    }

    @Test
    public void replaceItemLeavesListUntouchedForUnknownId() {
        Crate crate = new Crate("Test");
        CrateItem item = new CrateItem();
        crate.addItem(item);

        CrateItem unknown = new CrateItem();
        unknown.setId(item.getId() + 1);
        assertFalse(crate.replaceItem(unknown));
        assertEquals(1, crate.getItems().size());
        assertSame(item, crate.getItem(item.getId()));
    }

    @Test
    public void optionsCanBeAddedReadAndReplaced() {
        Crate crate = new Crate("Test");

        assertNull(crate.getOption(CrateOptionType.COOLDOWN));

        crate.addOption(CrateOptionType.COOLDOWN, 10);
        assertEquals(10, crate.getOption(CrateOptionType.COOLDOWN).getValue());

        crate.setOption(new CrateOption(CrateOptionType.COOLDOWN, 20));
        assertEquals(20, crate.getOption(CrateOptionType.COOLDOWN).getValue());
    }

    @Test
    public void chanceCountSumsItemChances() {
        Crate crate = new Crate("Test");
        CrateItem a = new CrateItem();
        a.setChance(10.0);
        CrateItem b = new CrateItem();
        b.setChance(20.0);
        crate.addItem(a);
        crate.addItem(b);

        assertEquals(30.0, crate.getChanceCount(), 0.0001);
    }

    @Test
    public void chanceCountKeepsFractionalPrecision() {
        // getChanceCount() used to sum into an int, silently truncating each
        // addition (1.5 + 1.5 came out as 2 instead of 3). Must stay exact now.
        Crate crate = new Crate("Test");
        CrateItem a = new CrateItem();
        a.setChance(1.5);
        CrateItem b = new CrateItem();
        b.setChance(1.5);
        crate.addItem(a);
        crate.addItem(b);

        assertEquals(3.0, crate.getChanceCount(), 0.0001);
    }
}
