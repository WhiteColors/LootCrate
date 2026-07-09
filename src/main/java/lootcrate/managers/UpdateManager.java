package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.core.ports.TaskScheduler;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;

public class UpdateManager extends BasicManager {
    private final TaskScheduler taskScheduler;
    private final int project;
    private URL checkURL;

    /** Latest version string fetched from Spigot; null until the first async check completes. */
    private volatile String newVersion;
    private volatile boolean updateAvailable = false;

    public UpdateManager(LootCrate plugin, OptionManager optionManager, TaskScheduler taskScheduler) {
        super(plugin);
        this.taskScheduler = taskScheduler;
        this.project = 87046;
        try {
            this.checkURL = new URL("https://api.spigotmc.org/legacy/update.php?resource=" + getProjectID());
        } catch (MalformedURLException e) {
        }
    }

    public int getProjectID() {
        return project;
    }

    public JavaPlugin getMainPlugin() {
        return this.getPlugin();
    }

    public String getResourceURL() {
        return "https://www.spigotmc.org/resources/" + project;
    }

    public String getNewVersion() {
        return newVersion != null ? newVersion : "None";
    }

    /**
     * True once a background check has found a version newer than the running one.
     * Never blocks: reads the result of the last completed async check.
     */
    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    /**
     * Kicks off an async version check against the Spigot API; refreshes
     * {@link #isUpdateAvailable()}/{@link #getNewVersion()} when it completes.
     * Never touches the network on the calling thread.
     */
    public void refreshUpdateStatus() {
        if (checkURL == null) return;
        taskScheduler.runTaskAsynchronously(() -> {
            try {
                URLConnection con = checkURL.openConnection();
                con.setConnectTimeout(5000);
                con.setReadTimeout(5000);
                String latest;
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
                    latest = reader.readLine();
                }
                if (latest != null) {
                    newVersion = latest;
                    updateAvailable = isNewer(latest, this.getPlugin().getDescription().getVersion());
                }
            } catch (IOException e) {
                this.getPlugin().getLogger().warning("Could not check for updates: " + e.getMessage());
            }
        });
    }

    /**
     * Compares two "x.y.z" version strings segment by segment (numeric, not
     * digit-concatenation - "1.0" must beat "0.11.7" and "0.9" must not beat "0.11.7").
     */
    static boolean isNewer(String remote, String current) {
        String[] remoteParts = remote.split("\\.");
        String[] currentParts = current.split("\\.");
        int length = Math.max(remoteParts.length, currentParts.length);
        for (int i = 0; i < length; i++) {
            int remotePart = part(remoteParts, i);
            int currentPart = part(currentParts, i);
            if (remotePart != currentPart)
                return remotePart > currentPart;
        }
        return false;
    }

    private static int part(String[] parts, int index) {
        if (index >= parts.length) return 0;
        try {
            return Integer.parseInt(parts[index].replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void sendNotificationCommandSender(CommandSender p) {
        p.sendMessage(ChatColor.YELLOW + "Running " + this.getPlugin().getName() + " v" + this.getPlugin().getDescription().getVersion());
        if (isUpdateAvailable()) {
            p.sendMessage(ChatColor.RED + "New update found! (v" + getNewVersion() + ").");
            p.sendMessage(ChatColor.RED + "Download @ " + getResourceURL());
        }
    }

    public void sendNotificationPlayer(Player p) {
        p.sendMessage(ChatColor.YELLOW + "Running " + this.getPlugin().getName() + " v" + this.getPlugin().getDescription().getVersion());
        if (isUpdateAvailable()) {
            p.sendMessage(ChatColor.RED + "New update found! (v" + getNewVersion() + ").");
            p.sendMessage(ChatColor.RED + "Download @ " + getResourceURL());
        }
    }

    @Override
    public void enable() {
        refreshUpdateStatus();
    }

    @Override
    public void disable() {

    }
}
