package lootcrate.gui.frames.menu;

import lootcrate.LootCrate;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.objects.Crate;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.concurrent.Callable;

public class CrateLocationFrame extends DynamicFrame {
    private final Player p;
    private final Crate crate;

    public CrateLocationFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 45);
        this.crate = crate;
        this.p = p;

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillLocations();
    }

    @Override
    public void previousPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateFrame(plugin, player, crate));
    }

    // methods


    public void fillLocations() {
        int index = 0;
        for (final Location l : plugin.getManager(CrateRepository.class).getCrateLocations(crate)) {
            final GUIItem item = new GUIItem(index, l.getBlock().getType(),
                    ChatColor.GOLD + "" + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ(),
                    ChatColor.AQUA + "" + l.getWorld().getName());

            item.setClickHandler(new Callable<Integer>() {
                public Integer call() {
                    item.setClickHandler(null);
                    p.teleport(l);
                    return 1;
                }
            });

            this.setItem(index, item);
            index++;
        }
    }

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;
        try {
            clicked.invokeClickHandler();
        } catch (Exception ex) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Error handling crate location click", ex);
        }
        e.setCancelled(true);
    }

}
