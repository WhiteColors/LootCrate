package lootcrate.gui.builder;

import lootcrate.LootCrate;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.ChatManager;
import lootcrate.managers.InventoryManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Single, globally-registered listener that dispatches Inventory click/drag/close events
 * to whichever DynamicFrame owns the inventory involved (via its DynamicGuiHolder).
 *
 * This replaces the old pattern where every BaseFrame subclass instance registered
 * itself (and each of its GUIItems) as a separate Bukkit listener.
 */
public class GuiClickDispatcher implements Listener {

    private final LootCrate plugin;

    /**
     * Players currently viewing a Dynamic GUI. Click/drag events fire for every
     * inventory server-wide, and Inventory#getHolder() can materialize a BlockState
     * snapshot for block inventories - this set lets those handlers bail out in O(1)
     * without touching the holder. Maintained via open/close/quit events (rare).
     */
    private final Set<UUID> openViewers = new HashSet<>();

    public GuiClickDispatcher(LootCrate plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent e) {
        if (holderOf(e.getInventory()) != null)
            openViewers.add(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        openViewers.remove(e.getPlayer().getUniqueId());
        plugin.getManager(InventoryManager.class).forgetPlayer(e.getPlayer().getUniqueId());
        plugin.getManager(ChatManager.class).forgetPlayer(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        if (!openViewers.contains(e.getWhoClicked().getUniqueId())) return;
        DynamicGuiHolder holder = holderOf(e.getInventory());
        if (holder == null) return;
        if (!e.getWhoClicked().equals(holder.getViewer())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        if (!openViewers.remove(e.getPlayer().getUniqueId())) return;
        DynamicGuiHolder holder = holderOf(e.getInventory());
        if (holder == null) return;
        if (!e.getPlayer().equals(holder.getViewer())) return;
        if (holder.getFrame() != null)
            holder.getFrame().onClose();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!openViewers.contains(e.getWhoClicked().getUniqueId())) return;
        DynamicGuiHolder holder = holderOf(e.getInventory());
        if (holder == null) return;

        if (!e.getWhoClicked().equals(holder.getViewer()))
            return;

        DynamicFrame frame = holder.getFrame();
        if (frame == null) return;

        if (e.getClickedInventory() != holder.getInventory()) {
            if (!frame.inputAllowed)
                e.setCancelled(true);
            return;
        }

        if (e.getCurrentItem() == null) {
            if (!frame.inputAllowed)
                e.setCancelled(true);
            return;
        }

        if (e.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && !frame.shiftClickAllowed) {
            e.setCancelled(true);
            return;
        }

        // override the guiclick - nav items
        if (e.getCurrentItem().equals(holder.getNavItems().getNavBlocker())) {
            e.setCancelled(true);
            return;
        }

        if (e.getCurrentItem().equals(holder.getNavItems().getNavClose())) {
            e.setCancelled(true);
            ((Player) e.getWhoClicked()).closeInventory();
            return;
        }

        if (e.getCurrentItem().equals(holder.getNavItems().getNavNext())) {
            e.setCancelled(true);
            frame.nextPage();
            return;
        }

        if (e.getCurrentItem().equals(holder.getNavItems().getNavPrev())) {
            e.setCancelled(true);
            frame.previousPage();
            return;
        }

        GUIItem clickedItem = holder.getContents()[e.getSlot()];

        frame.onItemClick(e, clickedItem);
    }

    private DynamicGuiHolder holderOf(Inventory inventory) {
        if (inventory == null) return null;
        InventoryHolder h = inventory.getHolder();
        if (h instanceof DynamicGuiHolder) return (DynamicGuiHolder) h;
        return null;
    }
}
