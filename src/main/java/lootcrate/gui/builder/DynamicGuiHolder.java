package lootcrate.gui.builder;

import lootcrate.gui.items.GUIItem;
import lootcrate.gui.items.NavItems;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * Replaces the old Frame/BaseFrame hierarchy. Owns the backing inventory and the
 * per-slot GUIItem contents. Actual click/drag/close dispatch is centralized in
 * {@link lootcrate.gui.builder.GuiClickDispatcher}, which is registered once globally
 * instead of once-per-frame (as BaseFrame used to do).
 */
public class DynamicGuiHolder implements InventoryHolder {

    private final int id;
    private final Player viewer;
    private final String title;
    private final int size;
    private GUIItem[] contents;
    private Inventory inventory;
    private final NavItems navItems;

    private DynamicFrame frame;

    public DynamicGuiHolder(Player viewer, String title, int size, NavItems navItems) {
        this.id = lootcrate.utils.ObjUtils.randomID(5);
        this.viewer = viewer;
        this.title = title;
        this.size = size;
        this.contents = new GUIItem[size];
        this.navItems = navItems;
    }

    public void setFrame(DynamicFrame frame) {
        this.frame = frame;
    }

    public DynamicFrame getFrame() {
        return frame;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public int getId() {
        return id;
    }

    public Player getViewer() {
        return viewer;
    }

    public String getTitle() {
        return title;
    }

    public int getSize() {
        return size;
    }

    public GUIItem[] getContents() {
        return contents;
    }

    public NavItems getNavItems() {
        return navItems;
    }

    public void setItem(int slot, GUIItem item) {
        if (slot >= contents.length || slot < 0)
            return;
        contents[slot] = item;
        inventory.setItem(slot, item.getItemStack());
    }

    public void fillBackground(org.bukkit.Material m) {
        for (int i = 0; i < inventory.getSize(); i++) {
            setItem(i, new GUIItem(i, m, " "));
        }
    }

    public void clearUsableItems(int usableSize) {
        for (int i = 0; i < usableSize; i++) {
            setItem(i, new GUIItem(i, org.bukkit.Material.AIR));
        }
    }

    public List<GUIItem> getUsableItems(int usableSize) {
        List<GUIItem> items = new ArrayList<>();
        for (int i = 0; i < usableSize; i++) {
            if (inventory.getItem(i) == null || inventory.getItem(i).getType() == org.bukkit.Material.AIR) continue;
            items.add(new GUIItem(i, inventory.getItem(i)));
        }
        return items;
    }

    public void generateNavigation() {
        setItem(getSize() - 1, new GUIItem(getSize() - 1, navItems.getNavBlocker()));
        setItem(getSize() - 2, new GUIItem(getSize() - 2, navItems.getNavBlocker()));
        setItem(getSize() - 3, new GUIItem(getSize() - 3, navItems.getNavNext()));
        setItem(getSize() - 4, new GUIItem(getSize() - 4, navItems.getNavBlocker()));
        setItem(getSize() - 5, new GUIItem(getSize() - 5, navItems.getNavClose()));
        setItem(getSize() - 6, new GUIItem(getSize() - 6, navItems.getNavBlocker()));
        setItem(getSize() - 7, new GUIItem(getSize() - 7, navItems.getNavPrev()));
        setItem(getSize() - 8, new GUIItem(getSize() - 8, navItems.getNavBlocker()));
        setItem(getSize() - 9, new GUIItem(getSize() - 9, navItems.getNavBlocker()));
    }
}
