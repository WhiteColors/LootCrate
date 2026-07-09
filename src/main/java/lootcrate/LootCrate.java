package lootcrate;

import lootcrate.core.ports.TaskScheduler;
import lootcrate.core.ports.WorldLookup;
import lootcrate.enums.*;
import lootcrate.events.listeners.CrateEventListener;
import lootcrate.gui.builder.GuiClickDispatcher;
import lootcrate.infra.bukkit.BukkitTaskScheduler;
import lootcrate.infra.bukkit.BukkitWorldLookup;
import lootcrate.managers.*;
import lootcrate.objects.*;
import org.bukkit.ChatColor;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class LootCrate extends JavaPlugin {
    private Metrics metrics;
    private HologramManager holoManager;

    /**
     * LinkedHashMap keyed by concrete class: insertion order is iteration order,
     * so enable()/disable() always run in the order managers are registered below
     * (unlike a HashMap<Integer, Manager>, whose iteration order isn't part of its
     * contract even though small integer keys happened to make it look stable).
     */
    private Map<Class<? extends Manager>, Manager> managersMap;

    @Override
    public void onEnable() {
        initSerial();
        initMetrics();

        registerConfig();
        createManagersMap();

        registerEvents(new CrateEventListener(this), new GuiClickDispatcher(this));


        toggleManagers(true);

        if(isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
        {
            holoManager = new HologramManager(this, getManager(OptionManager.class), getManager(CrateRepository.class));
            toggleManager(true, holoManager);
        }

        displayIntro();
        startReload();

        // Some hologram plugins finish registering their API a few ticks after onEnable(),
        // so a second reload catches crates/holograms created before that. Runs on the main
        // thread (unlike the old async version) since reload() touches the crate cache and
        // the Hologram API, neither of which is thread-safe.
        new BukkitRunnable(){

            @Override
            public void run() {
                reloadConfig();
                reload();

                if(getHoloManager() != null)
                {
                    getHoloManager().reload();
                }
            }

        }.runTaskLater(this, 80L);
    }

    private void createManagersMap() {

        managersMap = new LinkedHashMap<>();

        WorldLookup worldLookup = new BukkitWorldLookup();
        TaskScheduler taskScheduler = new BukkitTaskScheduler(this);

        OptionManager optionManager = new OptionManager(this);
        MessageManager messageManager = new MessageManager(this);
        FileManager fileManager = new FileManager(this);
        CustomizationManager customizationManager = new CustomizationManager(this);
        CrateRepository crateRepository = new CrateRepository(this, fileManager, worldLookup);
        KeyRepository keyRepository = new KeyRepository(this, crateRepository, fileManager);
        CrateManager crateManager = new CrateManager(this, crateRepository, messageManager, optionManager, keyRepository);
        InventoryManager inventoryManager = new InventoryManager(this, messageManager);
        CommandManager commandManager = new CommandManager(this, messageManager, crateManager, crateRepository);
        ChatManager chatManager = new ChatManager(this, messageManager);
        CooldownManager cooldownManager = new CooldownManager(this, fileManager);
        UpdateManager updateManager = new UpdateManager(this, optionManager, taskScheduler);

        // Insertion order below IS the enable() order (and the reverse is the
        // disable() order, since toggleManagers() just iterates values()).
        registerManager(optionManager);
        registerManager(updateManager);
        registerManager(messageManager);
        registerManager(fileManager);
        registerManager(customizationManager);
        registerManager(crateRepository);
        registerManager(crateManager);
        registerManager(keyRepository);
        registerManager(inventoryManager);
        registerManager(commandManager);
        registerManager(chatManager);
        registerManager(cooldownManager);

    }

    private void registerManager(Manager manager) {
        managersMap.put(manager.getClass(), manager);
    }

    @Override
    public void onDisable() {
        toggleManagers(false);
        if(isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
        {
            toggleManager(false, holoManager);
        }
    }

    private void registerEvents(Listener... array) {
        for (Listener l : array)
            this.getServer().getPluginManager().registerEvents(l, this);
    }

    private void toggleManagers(boolean enabled) {
        for (Manager m : managersMap.values()) {
            toggleManager(enabled, m);
        }
    }

    private void toggleManager(boolean enabled, Manager manager) {
        if (enabled)
            manager.enable();
        else
            manager.disable();
    }

    private void registerConfig() {
        this.saveDefaultConfig();
        this.getOrCreateConfigDefaults();
    }

    private void getOrCreateConfigDefaults() {
        File configFile = new File(getDataFolder(), "config.yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        InputStream defaultConfigStream = getResource("config.yml");
        if (defaultConfigStream != null) {
            FileConfiguration defaultConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(defaultConfigStream, StandardCharsets.UTF_8));

            for (Message message : Message.values()) {
                String key = "messages." + message.getKey();
                if (!config.contains(key)) {
                    config.set(key, defaultConfig.get(key));
                }
            }

            for (CustomizationOption option : CustomizationOption.values()) {
                String key = "custom-gui." + option.getKey();
                if (!config.contains(key)) {
                    config.set(key, defaultConfig.get(key));
                }
            }

            for (Option option : Option.values()) {
                String key = "options." + option.getKey();
                if (!config.contains(key)) {
                    config.set(key, defaultConfig.get(key));
                }
            }

            try {
                config.save(configFile);
            } catch (Exception e) {
                getLogger().log(Level.SEVERE, "Error : Cannot save config file !", e);
            }
        }
    }

    public void reload() {

        CrateRepository crateRepository = getManager(CrateRepository.class);
        KeyRepository keyRepository = getManager(KeyRepository.class);

        crateRepository.reload();
        keyRepository.reloadFileHandle();

        if (isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
            holoManager.reload();

    }

    private void displayIntro() {

        UpdateManager updateManager = getManager(UpdateManager.class);
        CrateRepository crateRepository = getManager(CrateRepository.class);

        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ChatColor.DARK_GRAY + "[  " + ChatColor.YELLOW + "LootCrate"
                + ChatColor.GREEN + " v" + this.getDescription().getVersion() + ChatColor.DARK_GRAY + "  ]");
        Bukkit.getConsoleSender().sendMessage("");
        Bukkit.getConsoleSender().sendMessage(ChatColor.DARK_GRAY + "Running " + ChatColor.YELLOW
                + this.getServer().getName() + " v" + this.getServer().getBukkitVersion() + ChatColor.DARK_GRAY + ".");
        if (updateManager.isUpdateAvailable())
            Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "Update Available (v" + updateManager.getNewVersion()
                    + "). Download here: " + updateManager.getResourceURL() + ChatColor.DARK_GRAY + ".");
        Bukkit.getConsoleSender().sendMessage(ChatColor.DARK_GRAY + "Loaded " + ChatColor.YELLOW
                + crateRepository.getCache().size() + ChatColor.DARK_GRAY + " crate(s).");
        if (isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
            Bukkit.getConsoleSender().sendMessage(ChatColor.DARK_GRAY + "Detected " + ChatColor.YELLOW
                    + "DecentHolograms" + ChatColor.DARK_GRAY + ".");
        else
            Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "No Hologram Plugin Found. Disabling Hologram Feature.");
        if (metrics != null)
            Bukkit.getConsoleSender().sendMessage(ChatColor.DARK_GRAY + "Detected " + ChatColor.YELLOW
                    + "bStats Metrics" + ChatColor.DARK_GRAY + ".");
        Bukkit.getConsoleSender().sendMessage("");
    }

    public boolean isHologramPluginDetected(HologramPlugin hologramPlugin) {
        return Bukkit.getPluginManager().isPluginEnabled(hologramPlugin.getPluginName());
    }

    private void initMetrics() {
        int pluginId = 9767;
        metrics = new Metrics(this, pluginId);
    }

    private void initSerial() {
        ConfigurationSerialization.registerClass(Crate.class);
        ConfigurationSerialization.registerClass(CrateKey.class);
        ConfigurationSerialization.registerClass(CrateOption.class);
        ConfigurationSerialization.registerClass(CrateItem.class);
        ConfigurationSerialization.registerClass(Cooldown.class);
    }

    private void startReload()
    {
        this.reloadConfig();
        this.reload();

        if(this.getHoloManager() != null)
        {
            this.getHoloManager().reload();
        }
    }


    // managersMap is keyed by each manager's own concrete class (registerManager() uses
    // manager.getClass()), and no Manager is ever subclassed in this project - so a direct
    // map lookup is exactly equivalent to the old isInstance() linear scan, just O(1)
    // instead of O(managers). Frames/listeners call this repeatedly per construction.
    @SuppressWarnings("unchecked")
    public <T extends Manager> T getManager(Class<T> clazz) {
        return (T) managersMap.get(clazz);
    }

    public HologramManager getHoloManager() {
        return holoManager;
    }
}
