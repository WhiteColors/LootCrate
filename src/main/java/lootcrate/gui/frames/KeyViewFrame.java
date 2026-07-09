package lootcrate.gui.frames;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.CustomizationOption;
import lootcrate.enums.Message;
import lootcrate.enums.Placeholder;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.*;
import lootcrate.objects.Crate;
import lootcrate.utils.ItemUtils;
import lootcrate.utils.ObjUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.List;

public class KeyViewFrame extends DynamicFrame {
    private final GUIItem claimAll;

    public KeyViewFrame(LootCrate plugin, Player p) {
        super(plugin, p, "Keys to Claim", 54);
        setUsableSize(getUsableSize()-1);
        this.claimAll = new GUIItem(usableSize, plugin.getManager(CustomizationManager.class).parseMaterial(CustomizationOption.CLAIM_MENU_CLAIMALL_MATERIAL), plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.CLAIM_MENU_CLAIMALL_NAME));

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillPage(0);
        this.setItem(usableSize, claimAll);
    }

    @Override
    protected int totalItemCount() {
        return plugin.getManager(KeyRepository.class).getCratesByUUID(player.getUniqueId()).size();
    }

    @Override
    protected void fillPage(int itemIndex) {
        List<Crate> crates = plugin.getManager(KeyRepository.class).getCratesByUUID(player.getUniqueId());
        for (int index = 0; index < getUsableSize() && itemIndex < crates.size(); index++, itemIndex++)
            this.setItem(index, new GUIItem(index, ItemUtils.addCrateID(plugin, crates.get(itemIndex).getKey().getItem(), crates.get(itemIndex).getId())));
    }


    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        e.setCancelled(true);

        if(clicked == claimAll)
        {
            // Claim every key before reopening the frame once, instead of the old
            // close+reopen-per-key loop (N reopens in a row for N pending keys).
            for(Crate c : plugin.getManager(KeyRepository.class).getCratesByUUID(player.getUniqueId()))
            {
                if (!claimKey(c)) break;
            }
            reopen();
            return;
        }

        if(clicked == null) return;
        Integer id = ItemUtils.getIDFromItem(plugin, clicked.getItemStack());
        if(id == null) return;
        Crate crate = plugin.getManager(CrateRepository.class).getCrateById(id);
        if(crate == null) return;
        claimKey(crate);
        reopen();

    }

    /** Gives the key's item and removes it from the pending cache. Returns false if the inventory is full. */
    private boolean claimKey(Crate crate)
    {
        if(player.getInventory().firstEmpty() == -1)
        {
            plugin.getManager(MessageManager.class).sendMessage(player, Message.LOOTCRATE_COMMAND_CLAIM_FULL_INVENTORY,
                    ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName(), Placeholder.PLAYER_NAME, player.getName()));
            return false;
        }
        player.getInventory().addItem(ObjUtils.assignCrateToKey(plugin, crate));
        plugin.getManager(MessageManager.class).sendMessage(player, Message.LOOTCRATE_COMMAND_CLAIM_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName()));
        plugin.getManager(KeyRepository.class).remove(player.getUniqueId(), crate);
        return true;
    }

    private void reopen() {
        plugin.getManager(InventoryManager.class).closeFrame(player, this);
        plugin.getManager(InventoryManager.class).openFrame(player, new KeyViewFrame(plugin, player));
    }






}
