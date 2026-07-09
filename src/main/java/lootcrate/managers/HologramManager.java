package lootcrate.managers;

import eu.decentsoftware.holograms.api.DHAPI;
import eu.decentsoftware.holograms.api.holograms.Hologram;
import eu.decentsoftware.holograms.api.holograms.HologramLine;
import eu.decentsoftware.holograms.api.holograms.HologramPage;
import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.HologramPlugin;
import lootcrate.objects.Crate;
import lootcrate.utils.ObjUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HologramManager extends BasicManager implements Manager {
    private final OptionManager optionManager;
    private final CrateRepository crateRepository;
    /** Hologram per crate location, so a single crate's holograms can be rebuilt
     *  without destroying and recreating every other crate's hologram on the server. */
    private Map<Location, Hologram> holograms;

    /**
     * Constructor for HolographicDisplaysManager
     *
     * @param plugin An instance of the plugin
     */
    public HologramManager(LootCrate plugin, OptionManager optionManager, CrateRepository crateRepository) {
        super(plugin);
        this.optionManager = optionManager;
        this.crateRepository = crateRepository;
        this.holograms = new HashMap<>();
    }

    public void createHologram(Block block, Crate crate) {
        double xOffset = (double) crate.getOption(CrateOptionType.HOLOGRAM_OFFSET_X).getValue();
        double yOffset = (double) crate.getOption(CrateOptionType.HOLOGRAM_OFFSET_Y).getValue();
        double zOffset = (double) crate.getOption(CrateOptionType.HOLOGRAM_OFFSET_Z).getValue();

        List<String> lines = new ArrayList<>();
        List<String> list = (List<String>) crate.getOption(CrateOptionType.HOLOGRAM_LINES).getValue();
        for (String line : list) {
            lines.add(ChatColor.translateAlternateColorCodes('&', line).replace("{crate_name}",
                    crate.getName().replace("{crate_id}", "" + crate.getId())));
        }
        Hologram hologram = DHAPI.createHologram(ObjUtils.getRandomString(5), block.getLocation().clone().add(xOffset, yOffset, zOffset), false, lines);
        holograms.put(block.getLocation(), hologram);
    }

    /** Destroys and recreates every hologram for every crate location. */
    public void reload() {
        for (Hologram holo : holograms.values())
            holo.delete();
        holograms.clear();
        for (Location l : crateRepository.getLocationList().keySet())
            rebuildAt(l);
    }

    /**
     * Rebuilds only the holograms at this crate's current locations, instead of the full
     * delete-everything-then-recreate-everything reload(). Used when a single crate's
     * hologram-affecting option changes (enabled/lines/offsets), which previously
     * triggered a full-server hologram rebuild for an unrelated change.
     */
    public void reloadForCrate(Crate crate) {
        for (Location l : crateRepository.getCrateLocations(crate))
            rebuildAt(l);
    }

    /**
     * Rebuilds (or creates) the hologram at a single location - the location's crate is
     * looked up fresh from the repository, so this reflects whatever crate/location
     * mapping is current. Used after a "/lootcrate set" on one location.
     */
    public void refreshLocation(Location l) {
        rebuildAt(l);
    }

    /**
     * Removes the hologram at a location without recreating one - used when a location
     * stops being a crate (unset, or the crate itself was deleted) so the leftover
     * hologram doesn't linger until the next full reload().
     */
    public void removeHologramAt(Location l) {
        Hologram existing = holograms.remove(l);
        if (existing != null)
            existing.delete();
    }

    private void rebuildAt(Location l) {
        if (l == null || l.getWorld() == null || l.getBlock() == null)
            return;
        Hologram existing = holograms.remove(l);
        if (existing != null)
            existing.delete();
        Crate crate = crateRepository.getLocationList().get(l);
        if (crate == null)
            return;
        if ((boolean) crate.getOption(CrateOptionType.HOLOGRAM_ENABLED).getValue())
            createHologram(l.getBlock(), crate);
    }

    @Override
    public void enable() {
        reload();
    }

    @Override
    public void disable() {
        for (Hologram holo : holograms.values())
            holo.delete();
    }
}
