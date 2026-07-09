package lootcrate.managers;

import lootcrate.enums.CrateOptionType;
import lootcrate.objects.Crate;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Exercises CooldownManager's in-memory cooldown logic. addCooldown() now also
 * persists on every call (not just disable()), so `config`/`file` are seeded via
 * reflection with an in-memory YamlConfiguration instead of going through a real
 * FileManager (which needs a running plugin/data folder).
 */
public class CooldownManagerTest {

    private CooldownManager manager;
    private Crate crate;
    private UUID player;

    @Before
    public void setUp() throws Exception {
        // FileManager(null) is safe here: saveFile(File, FileConfiguration) never
        // touches the plugin, only getDataFolder()/createFile() would (unused below).
        manager = new CooldownManager(null, new FileManager(null));
        setField(CooldownManager.class, "cooldowns", new ArrayList<>());
        setField(AbstractFileBackedStore.class, "config", new YamlConfiguration());
        setField(AbstractFileBackedStore.class, "file",
                java.nio.file.Files.createTempFile("cooldowns-test", ".yml").toFile());

        crate = new Crate("Test");
        crate.addOption(CrateOptionType.COOLDOWN, 60);
        player = UUID.randomUUID();
    }

    private void setField(Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(manager, value);
    }

    @Test
    public void addCooldownAcceptsIntegerOption() {
        manager.addCooldown(player, crate);
        assertTrue(manager.getCooldown(player, crate) != null);
        assertEquals(1, manager.getCooldownsForPlayer(player).size());
    }

    @Test
    public void addCooldownAcceptsNonIntegerNumberWithoutCrashing() {
        // Admins can hand-edit config.yml with a decimal even though COOLDOWN is
        // declared as DataType.INTEGER - a raw (int) cast used to throw ClassCastException.
        crate.addOption(CrateOptionType.COOLDOWN, 60.0);
        manager.addCooldown(player, crate);
        assertTrue(manager.getCooldown(player, crate) != null);
    }

    @Test
    public void addCooldownReplacesExistingEntryInsteadOfStacking() {
        manager.addCooldown(player, crate);
        manager.addCooldown(player, crate);
        manager.addCooldown(player, crate);

        assertEquals(1, manager.getCooldownsForPlayer(player).size());
    }

    @Test
    public void zeroCooldownIsNeverStored() {
        crate.addOption(CrateOptionType.COOLDOWN, 0);
        manager.addCooldown(player, crate);
        assertEquals(0, manager.getCooldownsForPlayer(player).size());
    }
}
