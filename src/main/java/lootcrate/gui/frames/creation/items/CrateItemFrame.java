package lootcrate.gui.frames.creation.items;

import lootcrate.LootCrate;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.frames.menu.CrateFrame;
import lootcrate.gui.items.GUIItem;

import lootcrate.managers.CrateRepository;
import lootcrate.managers.CustomizationManager;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

public class CrateItemFrame extends DynamicFrame {

    private static final Material BACKGROUND = Material.WHITE_STAINED_GLASS_PANE;
    private final Crate crate;

    public CrateItemFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 54);
        this.crate =  plugin.getManager(CrateRepository.class).getCrateById(crate.getId());

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        //fillBackground(BACKGROUND);
        fillPage(0);
    }

    // methods

    public GUIItem createGUIItem(int index, CrateItem item) {
        CustomizationManager customization = plugin.getManager(CustomizationManager.class);
        GUIItem guiItem = new GUIItem(index, item.getItem().clone());
        guiItem.addLoreLine(" ");
        guiItem.addLoreLine(ChatColor.DARK_GRAY + "---[Info]---");
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_ID) + item.getId());
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_CHANCE) + item.getChance() + "%");
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_MIN) + item.getMinAmount());
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_MAX) + item.getMaxAmount());
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_DISPLAY) + item.isDisplay());
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_INFO_COMMANDS));
        if(item.getCommands() != null)
            for (String command : item.getCommands())
                guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_COMMAND_FORMAT) + command);
        guiItem.addLoreLine(" ");
        guiItem.addLoreLine(customization.parseString(CustomizationOption.CRATE_ITEM_LEFT_CLICK_EDIT));
        guiItem.setCrateItem(item);
        return guiItem;
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        Player p = (Player) e.getWhoClicked();

        if (clicked == null) return;

        GUIItem itemClicked = clicked;

        if (itemClicked.getItemStack().getType() == BACKGROUND)
            return;


        CrateItem item = crate.getItem(this.getContents()[e.getSlot()].getCrateItem().getId());

        this.closeFrame(p, this);
        this.openFrame(p, new CrateItemCreationFrame(plugin, p, crate, item));
    }

    /** Items with no ItemStack, or an AIR one, are never shown - on any page. */
    private List<CrateItem> displayableItems() {
        List<CrateItem> result = new java.util.ArrayList<>();
        for (CrateItem item : crate.getItems())
            if (item != null && item.getItem().getType() != Material.AIR)
                result.add(item);
        return result;
    }

    @Override
    protected int totalItemCount() {
        return displayableItems().size();
    }

    @Override
    protected void fillPage(int itemIndex) {
        List<CrateItem> items = displayableItems();
        for (int index = 0; index < getUsableSize() && itemIndex < items.size(); index++, itemIndex++)
            this.setItem(index, createGUIItem(index, items.get(itemIndex)));
    }

    @Override
    protected void onBackFromFirstPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateFrame(plugin, player, crate));
    }
}
