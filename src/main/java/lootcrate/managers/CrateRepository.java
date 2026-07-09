package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.enums.AnimationStyle;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.FileType;
import lootcrate.enums.SortType;
import lootcrate.objects.Crate;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemorySection;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CrateRepository extends BasicManager {

    private static final String CRATE_PREFIX = "crates.";

    private List<Crate> cache;

    private final FileManager fileManager;
    private File crateFile;
    /**
     * In-memory copy of crates.yml. Every method used to call fileManager.getConfiguration(crateFile)
     * (a full YamlConfiguration.loadConfiguration() disk parse) on every read/write; now the config is
     * parsed once (enable()/reload()) and kept as the source of truth, only written back to disk once
     * per logical operation instead of being reloaded-then-rewritten on every single crate touched.
     */
    private FileConfiguration crateConfig;

    private final lootcrate.core.ports.WorldLookup worldLookup;
    private final Map<Location, Crate> locationList = new LinkedHashMap<Location, Crate>();
    private File locationFile;
    private FileConfiguration locationConfig;

    public CrateRepository(LootCrate plugin, FileManager fileManager, lootcrate.core.ports.WorldLookup worldLookup) {
        super(plugin);
        this.fileManager = fileManager;
        this.worldLookup = worldLookup;
        this.cache = new ArrayList<Crate>();
    }

    /**
     * Reloads the crate cache and the location list, re-reading both files from disk
     * (e.g. picks up manual edits to crates.yml before an admin runs /lootcrate reload).
     */
    public void reload() {
        crateConfig = fileManager.getConfiguration(crateFile);
        load();
        reloadLocations();
    }

    /**
     * Returns the crate placed at the given location, or null.
     */
    public Crate getByLocation(Location location) {
        return locationList.get(normalize(location));
    }

    /**
     * Location#equals/hashCode include yaw/pitch. Every Location this repository stores
     * comes from populateLocations() (built with the 4-arg world/x/y/z constructor, so
     * yaw/pitch default to 0), and today's callers only ever pass block locations
     * (getTargetBlockExact(...).getLocation(), event.getClickedBlock().getLocation()),
     * which also default to 0/0 - so lookups happen to line up. Normalizing every
     * externally-supplied Location to block coordinates with no yaw/pitch before it
     * touches locationList makes that a guarantee instead of a coincidence: a future
     * caller passing a location with real yaw/pitch (e.g. a player's eye location) would
     * otherwise never match. Built manually (not via location.getBlock()) so this stays
     * usable with a null world, as in the server-free unit tests for this class.
     */
    private Location normalize(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public void update(Crate crate) {
        crate = verify(crate);
        saveCrate(crate);

        cache.remove(crate);
        cache.add(crate);
    }

    /**
     * Assigns the next free, strictly-incrementing crate id and returns it.
     *
     * Crates used to get a random 3-digit id (ObjUtils.randomID(3), ~900 possible values,
     * no collision check) at construction time. Two crates created in the same session
     * could silently share an id, with getCrateById() always resolving to whichever one
     * appears first in the cache and shadowing the other - a later fix (assignUniqueId)
     * re-rolled on collision but kept the random scheme. This replaces it with a plain
     * counter: derived from the highest id currently in the cache rather than stored
     * separately, so it can never drift out of sync with the cache (including after a
     * manual crates.yml edit + /lootcrate reload, or the very first crate ever created).
     * Must be called right after construction, before the crate is added to the cache.
     */
    public int nextCrateId() {
        int max = 0;
        for (Crate crate : cache)
            max = Math.max(max, crate.getId());
        return max + 1;
    }

    public void rename(String oldCrate, Crate Crate) {
        overrideSave(oldCrate, Crate);
        cache.removeIf(c -> c.getId() == Crate.getId());
        cache.add(Crate);
    }

    public void remove(Crate Crate) {
        removeCrate(Crate);
        List<Crate> copiedCache = new ArrayList<Crate>(cache);

        for (Crate cacheCrate : copiedCache) {
            if (cacheCrate.getId() == Crate.getId())
                cache.remove(cacheCrate);
        }
    }

    public Crate getCrateById(int id) {
        for (Crate crate : cache) {
            if (crate.getId() == id)
                return crate;
        }
        return null;
    }

    public List<Crate> getCache() {
        return cache;
    }

    public void load() {
        cache = loadAllCrates();
        cache = verify(cache);
    }

    public List<Crate> verify(List<Crate> crates) {
        for (Crate crate : new ArrayList<Crate>(crates)) {
            crate = verify(crate);
        }

        return crates;
    }

    /**
     * Removes null/AIR items and backfills any option missing its default. Previously this
     * ran the option checks once per item (nested inside the item loop) and saved to disk
     * on every single missing option via update()/saveCrate() - for a crate with several
     * items and several missing options (e.g. right after adding a new CrateOptionType),
     * that was dozens of redundant disk writes for one crate. Now: one pass over items,
     * one pass over options, and a single save at the end only if something changed.
     */
    public Crate verify(Crate crate) {
        boolean changed = false;

        for (lootcrate.objects.CrateItem item : new ArrayList<>(crate.getItems())) {
            if (item.getItem() == null || item.getItem().getType() == Material.AIR) {
                Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "" + ChatColor.BOLD + "ERROR: " + ChatColor.RED + "Attempting to add a null or empty item to Crate: " + crate.getName());
                crate.removeItem(item);
                changed = true;
            }
        }

        if (crate.getOption(CrateOptionType.HOLOGRAM_ENABLED) == null) {
            crate.addOption(CrateOptionType.HOLOGRAM_ENABLED, true);
            changed = true;
        }
        if (crate.getOption(CrateOptionType.ANIMATION_STYLE) == null) {
            crate.addOption(CrateOptionType.ANIMATION_STYLE, AnimationStyle.RANDOM_GLASS.toString());
            changed = true;
        }
        if (crate.getOption(CrateOptionType.SOUND_VOLUME) == null) {
            crate.addOption(CrateOptionType.SOUND_VOLUME, 1);
            changed = true;
        }
        if (crate.getOption(CrateOptionType.SORT_TYPE) == null) {
            crate.addOption(CrateOptionType.SORT_TYPE, SortType.CHANCE.toString());
            changed = true;
        }
        if (crate.getOption(CrateOptionType.COOLDOWN) == null) {
            crate.addOption(CrateOptionType.COOLDOWN, 0);
            changed = true;
        }

        if (changed)
            saveCrate(crate);

        return crate;
    }

    public void save() {
        for (String key : crateConfig.getKeys(false)) {
            crateConfig.set(key, null);
        }

        for (Crate Crate : cache) {
            crateConfig.set(CRATE_PREFIX + Crate.getId(), Crate.serialize());
        }

        fileManager.saveFile(crateFile, crateConfig);
    }

    public Crate getCrateFromFile(String name) {
        if (crateConfig.get(CRATE_PREFIX + name) == null)
            return null;
        if (crateConfig.get(CRATE_PREFIX + name) instanceof MemorySection) {
            Map<String, Object> map = new HashMap<String, Object>();
            MemorySection m = (MemorySection) crateConfig.get(CRATE_PREFIX + name);
            map.put("Id", m.get("Id"));
            map.put("Name", m.get("Name"));
            map.put("Options", m.get("Options"));
            map.put("Key", m.get("Key"));
            map.put("Items", m.get("Items"));
            return new Crate(this.getPlugin(), map);
        } else
            return new Crate(this.getPlugin(), (Map<String, Object>) crateConfig.get(CRATE_PREFIX + name));
    }

    public List<Crate> loadAllCrates() {
        List<Crate> crates = new ArrayList<Crate>();
        if (crateConfig.getConfigurationSection(CRATE_PREFIX) == null)
            return crates;
        for (String s : crateConfig.getConfigurationSection(CRATE_PREFIX).getKeys(false)) {
            Crate crate = getCrateFromFile(s);
            if (crate != null)
                crates.add(crate);
        }
        return crates;
    }

    public void saveCrate(Crate crate) {
        crateConfig.set(CRATE_PREFIX + crate.getId(), crate.serialize());
        fileManager.saveFile(crateFile, crateConfig);
    }

    /**
     * Saves the given Crate as a replacement for the given name. Used only for renaming.
     */
    public void overrideSave(String oldName, Crate crate) {
        crateConfig.set(CRATE_PREFIX + oldName, null);
        crateConfig.set(CRATE_PREFIX + crate.getId(), crate.serialize());
        fileManager.saveFile(crateFile, crateConfig);
    }

    public void removeCrate(Crate crate) {
        crateConfig.set(CRATE_PREFIX + crate.getId(), null);
        fileManager.saveFile(crateFile, crateConfig);
    }

    public void reloadLocations() {
        locationConfig = fileManager.getConfiguration(locationFile);
        populateLocations();
    }

    public void addCrateLocation(Location l, Crate crate) {
        l = normalize(l);
        locationList.put(l, crate);
        UUID randomUUID = UUID.randomUUID();
        String uuid = findUUIDByLocation(l);
        if (uuid != null)
            randomUUID = UUID.fromString(uuid);
        locationConfig.set(randomUUID + ".Crate", crate.getId());
        locationConfig.set(randomUUID + ".Location", l.serialize());
        fileManager.saveFile(locationFile, locationConfig);
        populateLocations();
    }


    public void removeCrateLocation(Location l) {
        l = normalize(l);
        String uuid = findUUIDByLocation(l);
        if (uuid == null)
            return;
        locationConfig.set(uuid, null);
        locationList.remove(l);
        fileManager.saveFile(locationFile, locationConfig);
        populateLocations();
    }

    public void removeCrateLocation(Crate crate) {
        String uuid = findUUIDByCrate(crate);
        if (uuid == null)
            return;
        locationConfig.set(uuid, null);
        fileManager.saveFile(locationFile, locationConfig);
        populateLocations();
    }

    public String findUUIDByLocation(Location l) {
        l = normalize(l);
        for (String s : locationConfig.getKeys(false)) {
            ConfigurationSection section = locationConfig.getConfigurationSection(s + ".Location");
            if (section == null)
                continue;
            World world = resolveWorld(section);
            if (world == null)
                continue;
            Location loc = new Location(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"));
            if (l.equals(loc))
                return s;
        }
        return null;
    }

    /**
     * Resolves the world stored in a serialized Location section, supporting
     * both the legacy "world" name key and the "world_key" namespaced key.
     */
    private World resolveWorld(ConfigurationSection section) {
        String worldKey = section.getString("world_key");
        if (worldKey != null) {
            NamespacedKey key = NamespacedKey.fromString(worldKey.replace("minecraft:", ""));
            if (key != null) {
                for (World world : worldLookup.getWorlds())
                    if (world.getKey().equals(key))
                        return world;
            }
        }
        return worldLookup.getWorld(section.getString("world", ""));
    }

    public String findUUIDByCrate(Crate crate) {
        for (String s : locationConfig.getKeys(false)) {
            MemorySection section = (MemorySection) locationConfig.get(s);
            if (section.get("Crate") == null)
                continue;
            Crate crate2 = getCrateById(section.getInt("Crate"));
            if (crate2 == null)
                continue;
            if (crate.getId() == crate2.getId())
                return s;
        }
        return null;
    }

    public void populateLocations() {
        locationList.clear();
        for (String s : locationConfig.getKeys(false)) {
            ConfigurationSection section = locationConfig.getConfigurationSection(s + ".Location");
            if (section == null)
                continue;
            World world = resolveWorld(section);
            if (world == null)
                continue;
            Location loc = new Location(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"));
            Crate crate = getCrateById(locationConfig.getInt(s + ".Crate"));
            if (crate == null)
                continue;
            locationList.put(loc, crate);
        }
    }

    public Map<Location, Crate> getLocationList() {
        return locationList;
    }

    public List<Location> getCrateLocations(Crate crate) {
        List<Location> locations = new ArrayList<Location>();

        // Compares by id, not reference: update(crate) replaces cache entries (remove+add),
        // so a caller holding a different-but-equal Crate instance (e.g. after a reload)
        // must still match - every other lookup in this class already compares by id.
        for (Map.Entry<Location, Crate> entry : locationList.entrySet())
            if (entry.getValue() != null && entry.getValue().getId() == crate.getId())
                locations.add(entry.getKey());

        return locations;
    }

    @Override
    public void enable() {
        crateFile = fileManager.getFile(FileType.CRATES);
        crateConfig = fileManager.getConfiguration(crateFile);
        locationFile = fileManager.getFile(FileType.LOCATIONS);
        locationConfig = fileManager.getConfiguration(locationFile);
        load();
        populateLocations();
    }

    @Override
    public void disable() {

    }
}
