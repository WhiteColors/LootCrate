package lootcrate.gui.builder;

import lootcrate.LootCrate;
import lootcrate.gui.items.GUIItem;
import lootcrate.gui.items.NavItems;
import lootcrate.managers.InventoryManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.List;

/**
 * Replacement for the old Frame/BaseFrame/ExtendedFrame/CustomSizeFrame/AnimatedFrame
 * hierarchy. Concrete GUI screens extend this class instead of BaseFrame.
 *
 * Behavior preserved from BaseFrame:
 * - size defaults (45 for plain, 54 for "extended", 45 for "animated")
 * - nav items (close/next/prev/blocker) with the same slot layout
 * - click cancellation rules (InputAllowed / ShiftClickAllowed equivalents via flags)
 */
public abstract class DynamicFrame {

    protected final LootCrate plugin;
    protected final Player player;
    protected final DynamicGuiHolder holder;
    private final InventoryManager inventoryManager;
    protected int size;
    protected int usableSize;
    protected int page = 1;

    /** Equivalent of the old `InputAllowed` marker interface. */
    protected boolean inputAllowed = false;
    /** Equivalent of the old `ShiftClickAllowed` marker interface. */
    protected boolean shiftClickAllowed = false;

    protected DynamicFrame(LootCrate plugin, Player p, String title, int size) {
        this.plugin = plugin;
        this.player = p;
        this.inventoryManager = plugin.getManager(InventoryManager.class);
        this.size = size;
        this.usableSize = size - 9;
        NavItems navItems = new NavItems(plugin);
        this.holder = new DynamicGuiHolder(p, title, size, navItems);
        this.holder.setInventory(Bukkit.createInventory(holder, size, title));
        this.holder.setFrame(this);
    }

    public int getId() {
        return holder.getId();
    }

    public Player getViewer() {
        return player;
    }

    public String getTitle() {
        return holder.getTitle();
    }

    public GUIItem[] getContents() {
        return holder.getContents();
    }

    public Inventory getInventory() {
        return holder.getInventory();
    }

    public int getSize() {
        return size;
    }

    public int getUsableSize() {
        return usableSize;
    }

    public void setUsableSize(int usableSize) {
        this.usableSize = usableSize;
    }

    public DynamicGuiHolder getHolder() {
        return holder;
    }

    public void open() {
        inventoryManager.openFrame(player, this);
    }

    public void close() {
        inventoryManager.closeFrame(player, this);
    }

    public void setItem(int slot, GUIItem item) {
        holder.setItem(slot, item);
    }

    public void openFrame(Player p, DynamicFrame frame) {
        inventoryManager.openFrame(p, frame);
    }

    public void closeFrame(Player p, DynamicFrame frame) {
        // The old BaseFrame#closeFrame fired a GUICloseEvent that GUICloseListener handled
        // by calling InventoryManager#closeFrame - now that dispatch is centralized we call
        // InventoryManager directly and skip the redundant event round-trip.
        inventoryManager.closeFrame(p, frame);
    }

    public void fillBackground(Material m) {
        holder.fillBackground(m);
    }

    public void clearUsableItems() {
        holder.clearUsableItems(usableSize);
    }

    public List<GUIItem> getUsableItems() {
        return holder.getUsableItems(usableSize);
    }

    public void generateNavigation() {
        holder.generateNavigation();
    }

    public abstract void generateFrame();

    /**
     * Paging algorithm shared by every paged frame (was copy-pasted per frame).
     * Frames opt in by overriding {@link #hasNextPage()} and {@link #fillPage(int)};
     * frames that navigate to a parent menu when paging back from page 1 override
     * {@link #onBackFromFirstPage()}.
     */
    public void nextPage() {
        if (!hasNextPage()) return;
        clearUsableItems();
        page++;
        fillPage((page * usableSize) - usableSize);
    }

    public void previousPage() {
        if (page == 1) {
            onBackFromFirstPage();
            return;
        }
        clearUsableItems();
        page--;
        fillPage((page * usableSize) - usableSize);
    }

    /**
     * Whether the frame can advance to another page. Default implementation compares the
     * absolute item count reachable after paging forward against {@link #totalItemCount()} -
     * NOT just whether the current page happens to be full. A page that is exactly full
     * (item count is a multiple of usableSize) is still the last page and must not report
     * a next page; the old per-frame overrides only checked page-fill and got this wrong.
     * Frames that don't page (return 0 from totalItemCount(), the default) never advance.
     */
    protected boolean hasNextPage() {
        return page * usableSize < totalItemCount();
    }

    /**
     * Total number of items in the collection being paged (crates, crate items, sounds...).
     * Used by the default {@link #hasNextPage()}. Default 0 means "not paged".
     */
    protected int totalItemCount() {
        return 0;
    }

    /** Fills the usable area for the current page, starting at the given absolute content index. */
    protected void fillPage(int startIndex) {
    }

    /** Called when paging back from the first page. Default: stay put. */
    protected void onBackFromFirstPage() {
    }

    /**
     * Called by GuiClickDispatcher for every click inside this frame's inventory,
     * after nav-item / paging / blocker clicks have already been intercepted.
     * Equivalent of the old onGUIItemClick(GUIItemClickEvent) handlers.
     */
    public abstract void onItemClick(InventoryClickEvent e, GUIItem clicked);

    /**
     * Called once when the inventory is closed (equivalent of BaseFrame#unregisterFrame,
     * which used to unregister the per-frame Bukkit listener). Default is a no-op since
     * dispatch is now centralized; overridden only where the old frame did extra cleanup.
     */
    public void onClose() {
    }
}
