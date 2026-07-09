package lootcrate.managers;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.Message;
import lootcrate.enums.Placeholder;
import lootcrate.enums.SortType;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import lootcrate.utils.InventoryUtils;
import lootcrate.utils.ItemUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class InventoryManager extends BasicManager {

    /**
     * Tracks which DynamicFrame (by id) each player currently has open. A player only
     * ever has one Dynamic GUI open at a time, so a single map entry per player fully
     * replaces the old List<PlayerFrameMatch> (O(1) lookups instead of linear scans).
     */
    private final Map<UUID, Integer> openFrames;
    private final MessageManager messageManager;
    /**
     * Constructor for InventoryManager
     *
     * @param plugin An instance of the plugin
     */
    public InventoryManager(LootCrate plugin, MessageManager messageManager) {
        super(plugin);
        this.messageManager = messageManager;
        this.openFrames = new HashMap<>();
    }

    /**
     * @param crate
     * @return
     */
    public List<ItemStack> addCrateEffects(Crate crate, SortType sortType) {
        List<CrateItem> items = new ArrayList<CrateItem>(crate.getItems());
        List<ItemStack> newList = new ArrayList<ItemStack>();
        InventoryUtils.sort(items, sortType);
        for (CrateItem item : new ArrayList<>(items)) {
            ItemStack itemStack = item.getItem().clone();
            ItemUtils.addRandomizer(this.getPlugin(), itemStack);
            if ((boolean) crate.getOption(CrateOptionType.DISPLAY_CHANCES).getValue()) {
                if (itemStack.getType() == Material.AIR) continue;
                ItemMeta meta = ItemUtils.getOrCreateItemMeta(itemStack);
                List<String> lore = meta.getLore() == null ? new ArrayList<>() : meta.getLore();
                lore.add(" ");
                lore.add(messageManager.parseMessage(Message.CHANCE,
                        ImmutableMap.of(Placeholder.ITEM_CHANCE, item.getChance() + "")));
                meta.setLore(lore);
                itemStack.setItemMeta(meta);

            }
            newList.add(itemStack);
        }
        return newList;
    }


    public void openFrame(Player p, DynamicFrame frame) {
        openFrames.put(p.getUniqueId(), frame.getId());
        p.openInventory(frame.getInventory());
    }

    public void closeFrame(Player p, DynamicFrame frame) {
        Integer openFrameId = openFrames.get(p.getUniqueId());
        if (openFrameId != null && openFrameId == frame.getId())
            p.closeInventory();
        openFrames.remove(p.getUniqueId());
    }

    /** Called on player quit to drop their tracked frame (they can't have one open anymore). */
    public void forgetPlayer(UUID uuid) {
        openFrames.remove(uuid);
    }

    @Override
    public void enable() {

    }

    @Override
    public void disable() {

    }
}
