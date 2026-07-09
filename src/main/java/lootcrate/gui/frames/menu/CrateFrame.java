package lootcrate.gui.frames.menu;

import lootcrate.LootCrate;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.frames.creation.items.CrateItemFrame;
import lootcrate.gui.frames.menu.option.CrateOptionMainMenuFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CustomizationManager;
import lootcrate.objects.Crate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class CrateFrame extends DynamicFrame {
    private final Crate crate;

    public CrateFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName() + "§7 : " + crate.getId(), 45);
        this.crate = crate;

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
        CustomizationManager customization = plugin.getManager(CustomizationManager.class);
        this.setItem(19, new GUIItem(19, Material.BRICKS,
                customization.parseString(CustomizationOption.CRATE_VIEW_ITEMS_NAME),
                customization.parseString(CustomizationOption.CRATE_VIEW_ITEMS_LORE)));
        this.setItem(12, new GUIItem(12, Material.TRIPWIRE_HOOK,
                customization.parseString(CustomizationOption.CRATE_VIEW_KEY_NAME),
                customization.parseString(CustomizationOption.CRATE_VIEW_KEY_LORE)));
        this.setItem(14, new GUIItem(14, Material.ENDER_PEARL,
                customization.parseString(CustomizationOption.CRATE_VIEW_LOCATIONS_NAME),
                customization.parseString(CustomizationOption.CRATE_VIEW_LOCATIONS_LORE)));
        this.setItem(25, new GUIItem(25, Material.ANVIL,
                customization.parseString(CustomizationOption.CRATE_VIEW_OPTIONS_NAME),
                customization.parseString(CustomizationOption.CRATE_VIEW_OPTIONS_LORE)));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        ItemStack item = clicked.getItemStack();

        DynamicFrame frameToOpen = null;

        switch (item.getType()) {
            case BRICKS:
                frameToOpen = new CrateItemFrame(plugin, p, crate);
                break;
            case TRIPWIRE_HOOK:
                frameToOpen = new CrateKeyFrame(plugin, p, crate);
                break;
            case ENDER_PEARL:
                frameToOpen = new CrateLocationFrame(plugin, p, crate);
                break;
            case ANVIL:
                frameToOpen = new CrateOptionMainMenuFrame(plugin, p, crate);
                break;
            default:
                return;
        }

        this.closeFrame(p, this);
        this.openFrame(p, frameToOpen);
    }

    @Override
    public void previousPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateListFrame(plugin, player));
    }
}
