package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.enums.FileType;
import lootcrate.objects.Crate;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Maps each player's UUID to the ids of the crates they hold pending virtual keys for.
 */
public class KeyRepository extends BasicManager {

    private static final String KEY_PREFIX = "keys.";

    private final CrateRepository crateRepository;
    private final FileManager fileManager;
    private Map<UUID, List<Integer>> cache;
    private File keyFile;

    public KeyRepository(LootCrate plugin, CrateRepository crateRepository, FileManager fileManager) {
        super(plugin);
        this.crateRepository = crateRepository;
        this.fileManager = fileManager;
        cache = new HashMap<>();
    }

    public void update(UUID uuid, Crate crate) {
        List<Integer> integerList = new ArrayList<>();
        integerList.addAll(getCrateIDSByUUID(uuid));
        integerList.add(crate.getId());
        cache.put(uuid, integerList);
    }

    public void remove(UUID uuid, Crate crate) {
        if(!cache.containsKey(uuid)) return;

        List<Integer> integerList = new ArrayList<>(getCrateIDSByUUID(uuid));
        integerList.remove((Integer) crate.getId());

        // Drop the entry entirely once empty instead of leaving an empty list around -
        // otherwise hasKeys(uuid) keeps reporting true for a player with zero pending
        // keys, and keys.yml accumulates empty UUID entries forever.
        if (integerList.isEmpty())
            cache.remove(uuid);
        else
            cache.put(uuid, integerList);

    }

    public boolean contains(UUID uuid, Crate crate) {
        if (!cache.containsKey(uuid))
            return false;

        return cache.get(uuid).contains(crate.getId());
    }

    private List<Integer> getCrateIDSByUUID(UUID uuid)
    {
        return cache.get(uuid) == null ? new ArrayList<>() : cache.get(uuid);
    }

    public List<Crate> getCratesByUUID(UUID uuid)
    {
        List<Crate> crateList = new ArrayList<>();
        for(int i : getCrateIDSByUUID(uuid))
        {
            if(crateRepository.getCrateById(i) != null)
                crateList.add(crateRepository.getCrateById(i));
        }
        return crateList;
    }


    public Map<UUID, List<Integer>> getCache() {
        return cache;
    }

    public boolean hasKeys(UUID uuid)
    {
        return cache.containsKey(uuid);
    }

    public void load() {
        cache = loadCache();
    }

    /**
     * Wipes the Keys file, then saves the full cache into it.
     * Previously loaded+wiped+saved, then saveCache() loaded the same file again and
     * saved a second time - one load/save cycle is enough since both operate on keyFile.
     */
    public void save() {
        FileConfiguration config = fileManager.getConfiguration(keyFile);

        for (String key : config.getKeys(false)) {
            config.set(key, null);
        }

        for (UUID uuid : cache.keySet()) {
            config.set(KEY_PREFIX + uuid, cache.get(uuid));
        }

        fileManager.saveFile(keyFile, config);
    }

    public Map<UUID, List<Integer>> loadCache()
    {
        FileConfiguration config = fileManager.getConfiguration(keyFile);
        Map<UUID, List<Integer>> map = new HashMap();

        if(config.getConfigurationSection(KEY_PREFIX) == null) return new HashMap<>();

        for (String s : config.getConfigurationSection(KEY_PREFIX).getKeys(false)) {
            List<Integer> integerList = config.getIntegerList(KEY_PREFIX + s);
            map.put(UUID.fromString(s), integerList);
        }

        return map;
    }

    private void loadFiles() {
        keyFile = fileManager.getFile(FileType.KEYS);
    }

    /**
     * Re-fetches the file handle only, without touching the in-memory cache - kept
     * distinct from a full reload() since LootCrate#reload() only needs the former.
     */
    public void reloadFileHandle() {
        loadFiles();
    }

    @Override
    public void enable() {
        loadFiles();
        load();
    }

    @Override
    public void disable() {
        save();
    }
}
