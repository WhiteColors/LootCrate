package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.FileType;
import lootcrate.objects.Cooldown;
import lootcrate.objects.Crate;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;

public class CooldownManager extends AbstractFileBackedStore {

    private final String PREFIX = "cooldowns";
    private List<Cooldown> cooldowns;

    public CooldownManager(LootCrate plugin, FileManager fileManager) {
        super(plugin, fileManager);
    }

    @Override
    public void enable() {
        this.cooldowns = new ArrayList<>();
        loadFile();
    }

    @Override
    public void disable() {
        saveFile();
    }

    private void loadFile() {
        loadConfig(FileType.COOLDOWNS);
        FileConfiguration configuration = config;

        if (!configuration.contains(PREFIX))
            return;

        List<?> rawList = configuration.getList(PREFIX);
        if (rawList == null)
            return;

        // A hand-edited or corrupted cooldowns.yml (wrong node type, or an entry missing
        // an expected key) used to throw ClassCastException/NullPointerException straight
        // out of enable(), aborting manager startup entirely. Skip only the bad entry and
        // log it instead, so one corrupted cooldown doesn't take down the whole cache.
        for (Object entry : rawList) {
            if (!(entry instanceof Map)) {
                getPlugin().getLogger().warning("Skipping malformed cooldown entry in cooldowns.yml (not a map): " + entry);
                continue;
            }
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> serializedCooldown = (Map<String, Object>) entry;
                cooldowns.add(new Cooldown(serializedCooldown));
            } catch (RuntimeException e) {
                getPlugin().getLogger().warning("Skipping malformed cooldown entry in cooldowns.yml: " + e.getMessage());
            }
        }
    }

    private void saveFile() {
        List<Map<String, Object>> serializedCooldowns = new ArrayList<>();
        for (Cooldown cooldown : cooldowns) {
            serializedCooldowns.add(cooldown.serialize());
        }

        config.set(PREFIX, serializedCooldowns);
        saveConfig();
    }



    public void addCooldown(UUID playerUUID, Crate crate) {
        int cooldownTime = ((Number) crate.getOption(CrateOptionType.COOLDOWN).getValue()).intValue();
        if(cooldownTime == 0) return;

        // Replace rather than stack: an existing entry for this (player, crate) pair
        // would otherwise remain in the list forever, since getCooldown() always
        // matches the first one found and canOpen() only removes that one on expiry.
        Cooldown existing = getCooldown(playerUUID, crate);
        if (existing != null)
            cooldowns.remove(existing);

        cooldowns.add(new Cooldown(playerUUID, crate.getId(), System.currentTimeMillis(), cooldownTime));

        // Persist immediately (not just on disable()) so an unclean server shutdown
        // (crash, kill -9) doesn't let players bypass every active cooldown on restart.
        saveFile();
    }

    public boolean canOpen(UUID playerUUID, Crate crate) {
        Cooldown cooldown = getCooldown(playerUUID, crate);
        if(cooldown == null) return true;
        if(cooldown.isOver()) {
            cooldowns.remove(cooldown);
            return true;
        }
        return false;
    }

    public double timeLeft(UUID playerUUID, Crate crate) {
        Cooldown cooldown = getCooldown(playerUUID, crate);
        if(cooldown == null) return 0D;
        return cooldown.getTimeLeft();
    }

    public Cooldown getCooldown(UUID playerUUID, Crate crate) {
        for(Cooldown cooldown : cooldowns) {
            if(cooldown.getUuid().equals(playerUUID) && crate.getId() == cooldown.getCrateId()) return cooldown;
        }
        return null;
    }

    public List<Cooldown> getCooldownsForPlayer(UUID uuid) {
        List<Cooldown> cooldownList = new ArrayList<>();
        for(Cooldown cooldown : cooldowns) {
            if(cooldown.getUuid().equals(uuid)) cooldownList.add(cooldown);
        }
        return cooldownList;
    }

}
