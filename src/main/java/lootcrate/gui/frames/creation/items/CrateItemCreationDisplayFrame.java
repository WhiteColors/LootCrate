package lootcrate.gui.frames.creation.items;

import lootcrate.LootCrate;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class CrateItemCreationDisplayFrame extends DynamicFrame {
    private final Crate crate;
    private CrateItem crateItem;
    public CrateItemCreationDisplayFrame(LootCrate plugin, Player p, Crate crate, CrateItem item) {
        super(plugin, p, "", 54);
        this.crate = crate;
        this.crateItem = item;

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillOptions();
    }

    // methods

    public void fillBackground(Material m) {
        for (int i = 0; i < getInventory().getSize(); i++) {
            this.setItem(i, new GUIItem(i, m));
        }
    }

    public void fillOptions() {

        if(crateItem.isDisplay())
            this.setItem(13, new GUIItem(13, Material.NAME_TAG, ChatColor.GOLD + "Display Only",
                    ChatColor.GREEN + "True", "", ChatColor.GRAY + "If you want this reward", ChatColor.GRAY + "to only run commands", ChatColor.GRAY + "set this to " + ChatColor.GREEN + "TRUE"));
        else
            this.setItem(13, new GUIItem(13, Material.NAME_TAG, ChatColor.GOLD + "Display Only",
                    ChatColor.RED + "False", "", ChatColor.GRAY + "If you want this reward", ChatColor.GRAY + "to only run commands", ChatColor.GRAY + "set this to " + ChatColor.GREEN + "TRUE"));

        this.setItem(20, new GUIItem(20, Material.SLIME_BALL, ChatColor.GREEN + "True"));
        this.setItem(24, new GUIItem(24, Material.FIRE_CHARGE, ChatColor.RED + "False"));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        switch (clicked.getItemStack().getType()) {
            case SLIME_BALL:
                crateItem.setDisplay(true);
                plugin.getManager(CrateRepository.class).update(crate);
                fillOptions();
                break;
            case FIRE_CHARGE:
                crateItem.setDisplay(false);
                plugin.getManager(CrateRepository.class).update(crate);
                fillOptions();
                break;
            default:
                break;
        }

        e.setCancelled(true);
    }

    @Override
    public void previousPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateItemCreationFrame(plugin, player, crate, crateItem));
        return;
    }
}
