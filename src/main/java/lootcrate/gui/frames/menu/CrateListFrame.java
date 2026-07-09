package lootcrate.gui.frames.menu;

import lootcrate.LootCrate;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.CustomizationManager;
import lootcrate.objects.Crate;
import lootcrate.utils.ItemUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class CrateListFrame extends DynamicFrame {
    private final List<Crate> crates;

    public CrateListFrame(LootCrate plugin, Player p) {
        super(plugin, p, plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.ALL_CRATES_MENU_TITLE), 54);
        crates = plugin.getManager(CrateRepository.class).getCache();

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        //fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillPage(0);
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        ItemStack item = clicked.getItemStack();

        if (item.getType() != Material.CHEST)
            return;

        String idFromLore = ChatColor.stripColor(ItemUtils.getOrCreateItemMeta(item).getLore().get(0));
        Crate crate = plugin.getManager(CrateRepository.class).getCrateById(Integer.parseInt(idFromLore));

        CrateFrame crateFrame = new CrateFrame(plugin, p, crate);

        this.closeFrame(p, this);
        this.openFrame(p, crateFrame);
    }

    @Override
    protected int totalItemCount() {
        return crates.size();
    }

    @Override
    protected void fillPage(int itemIndex) {
        for (int index = 0; index < getUsableSize() && itemIndex < crates.size(); index++, itemIndex++)
            this.setItem(index, new GUIItem(index, Material.CHEST, "§f" + crates.get(itemIndex).getName(),
                    ChatColor.GRAY + "" + crates.get(itemIndex).getId()));
    }

    @Override
    protected void onBackFromFirstPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateMainMenuFrame(plugin, player));
    }
}
