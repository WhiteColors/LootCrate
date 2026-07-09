package lootcrate.gui.frames.menu;

import lootcrate.LootCrate;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateKey;
import lootcrate.utils.ObjUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class CrateKeyFrame extends DynamicFrame {
    private final Crate crate;

    public CrateKeyFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 45);
        this.crate = crate;
        this.inputAllowed = true;

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillOptions();
    }

    // methods

    public void fillOptions() {
        if(crate.getKey().getItem() != null)
            this.setItem(13, new GUIItem(13, crate.getKey()));
        else
            this.setItem(13, new GUIItem(13, Material.BARRIER, "§4Key not set"));
        this.setItem(29, new GUIItem(29, Material.LIME_DYE, ChatColor.GREEN + "Set Key"));
        this.setItem(31, new GUIItem(31, Material.AIR));
        this.setItem(33, new GUIItem(33, Material.RED_DYE, ChatColor.RED + "Cancel"));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        Player p = (Player) e.getWhoClicked();

        if (e.getSlot() == 31)
            return;

        if (e.getSlot() == 13) {
            ItemStack key = ObjUtils.assignCrateToKey(plugin, crate);
            if(key != null){
                p.getInventory().addItem(key);
            }
            return;
        }

        if (clicked == null) return;
        ItemStack item = clicked.getItemStack();

        switch (item.getType()) {
            case LIME_DYE:
                if (p.getOpenInventory().getTopInventory().getItem(31) == null)
                    return;
                crate.setKey(new CrateKey(this.getInventory().getItem(31), false));
                plugin.getManager(CrateRepository.class).update(crate);
                this.closeFrame(p, this);
                this.openFrame(p, new CrateKeyFrame(plugin, p, crate));
                break;
            case RED_DYE:
                if (p.getOpenInventory().getTopInventory().getItem(31) == null)
                    return;
                p.getInventory().addItem(this.getInventory().getItem(31));
                this.setItem(31, new GUIItem(31, Material.AIR));
                break;
            default:
                return;
        }
    }

    @Override
    protected void onBackFromFirstPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateFrame(plugin, player, crate));
    }
}
