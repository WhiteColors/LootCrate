package lootcrate.gui.frames;

import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.SortType;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.InventoryManager;
import lootcrate.objects.Crate;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class CrateViewFrame extends DynamicFrame {
    private final Crate crate;
    private SortType sortType;
    /**
     * addCrateEffects() clones every item, sorts them, and rebuilds the "chance" lore -
     * it only depends on `crate`/`sortType`, both fixed for this frame's lifetime, so
     * it's computed once here instead of on every generateFrame()/fillPage() call
     * (i.e. on every single page change).
     */
    private final List<ItemStack> displayItems;

    public CrateViewFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 54);
        this.crate = plugin.getManager(CrateRepository.class).getCrateById(crate.getId());
        this.sortType = SortType.CHANCE;
        if(crate.getOption(CrateOptionType.SORT_TYPE) != null) {
            this.sortType = SortType.valueOf(crate.getOption(CrateOptionType.SORT_TYPE).getValue().toString());
        }
        this.displayItems = plugin.getManager(InventoryManager.class).addCrateEffects(this.crate, sortType);

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillPage(0);
    }

    @Override
    protected int totalItemCount() {
        return displayItems.size();
    }

    @Override
    protected void fillPage(int itemIndex) {
        for (int index = 0; index < getUsableSize() && itemIndex < displayItems.size(); index++, itemIndex++)
            this.setItem(index, new GUIItem(index, displayItems.get(itemIndex)));
    }


    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        e.setCancelled(true);
    }



}
