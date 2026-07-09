package lootcrate.gui.frames.creation.items;

import lootcrate.LootCrate;
import lootcrate.enums.ChatState;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.ChatManager;
import lootcrate.objects.ChatSession;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

public class CrateItemCreationCommandsFrame extends DynamicFrame {
    private final Crate crate;
    private CrateItem crateItem;

    public CrateItemCreationCommandsFrame(LootCrate plugin, Player p, Crate crate, CrateItem item) {
        super(plugin, p, "", 54);
        this.crate = crate;
        this.crateItem = item;
        this.usableSize = getUsableSize()-1;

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
        int index = 0;
        for (String command : crateItem.getCommands()) {
            this.setItem(index, createGUIItem(index, command));
            index++;
        }

        this.setItem(44, new GUIItem(44, Material.WRITABLE_BOOK, ChatColor.GREEN + "New Command"));
    }

    public GUIItem createGUIItem(int index, String command) {
        GUIItem guiItem = new GUIItem(index, Material.PAPER, ChatColor.GRAY + "/" + command);
        guiItem.addLoreLine("");
        guiItem.addLoreLine(ChatColor.RED + "Left-Click to Remove");
        return guiItem;
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        Material type = clicked.getItemStack().getType();


        if(type == Material.PAPER)
        {
            e.setCancelled(true);

            crateItem.getCommands().remove(e.getSlot());
            crate.replaceItem(crateItem);
            plugin.getManager(CrateRepository.class).update(crate);

            this.closeFrame(p, this);
            this.openFrame(p, new CrateItemCreationCommandsFrame(plugin, p, crate, crateItem));
        }

        if(type == Material.WRITABLE_BOOK)
        {
            e.setCancelled(true);
            plugin.getManager(ChatManager.class).addPlayer(p, new ChatSession(ChatState.ADD_ITEM_COMMAND, crate, crateItem));
            plugin.getManager(ChatManager.class).sendNotification(p);
            e.setCancelled(true);
            this.close();
        }

    }

    @Override
    protected boolean hasNextPage() {
        // The original nextPage() had no full-page guard: it always advances,
        // even into blank pages - preserved as-is.
        return true;
    }

    @Override
    protected void fillPage(int itemIndex) {
        List<String> commands = crateItem.getCommands();
        for (int index = 0; index < getUsableSize() && itemIndex < commands.size(); index++, itemIndex++)
            this.setItem(index, createGUIItem(index, commands.get(itemIndex)));
    }

    @Override
    protected void onBackFromFirstPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateItemCreationFrame(plugin, player, crate, crateItem));
    }
}
