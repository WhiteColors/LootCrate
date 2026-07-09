package lootcrate.gui.frames.menu;

import lootcrate.LootCrate;
import lootcrate.enums.ChatState;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.ChatManager;
import lootcrate.managers.CustomizationManager;
import lootcrate.objects.ChatSession;
import lootcrate.objects.Crate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class CrateMainMenuFrame extends DynamicFrame {
    private final List<Crate> crates;

    public CrateMainMenuFrame(LootCrate plugin, Player p) {
        super(plugin, p, plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.CRATES_MAIN_MENU_TITLE), 54);
        crates = plugin.getManager(CrateRepository.class).getCache();

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillItems();
    }

    private void fillItems()
    {
        this.setItem(20, new GUIItem(20, Material.CRAFTING_TABLE, plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.MAIN_CREATE_NEW_CRATE)));
        this.setItem(24, new GUIItem(24, Material.CHEST, plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.MAIN_VIEW_ALL_CRATES)));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        ItemStack item = clicked.getItemStack();

        if(item.getType() == Material.CHEST)
        {
            e.setCancelled(true);
            this.closeFrame(p, this);
            this.openFrame(p, new CrateListFrame(plugin, p));
        }

        if(item.getType() == Material.CRAFTING_TABLE)
        {
            e.setCancelled(true);
            this.closeFrame(p, this);
            plugin.getManager(ChatManager.class).addPlayer(p, new ChatSession(ChatState.CREATE_CRATE_NAME, null));
            plugin.getManager(ChatManager.class).sendNotification(p);
        }
        e.setCancelled(true);
    }
}
