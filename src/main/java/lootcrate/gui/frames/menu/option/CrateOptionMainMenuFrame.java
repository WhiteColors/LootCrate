package lootcrate.gui.frames.menu.option;

import lootcrate.LootCrate;
import lootcrate.enums.ChatState;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.frames.menu.*;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.ChatManager;
import lootcrate.managers.CustomizationManager;
import lootcrate.objects.ChatSession;
import lootcrate.objects.Crate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class CrateOptionMainMenuFrame extends DynamicFrame {
    private final Crate crate;

    public CrateOptionMainMenuFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 45);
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

    public void fillBackground(Material m) {
        for (int i = 0; i < getInventory().getSize(); i++) {
            this.setItem(i, new GUIItem(i, m));
        }
    }

    public void fillOptions() {
        CustomizationManager customization = plugin.getManager(CustomizationManager.class);
        this.setItem(4,
                new GUIItem(4, Material.SLIME_BALL, customization.parseString(CustomizationOption.CRATE_OPTIONS_COOLDOWN_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_COOLDOWN_LORE)));
        this.setItem(10,
                new GUIItem(10, Material.NAME_TAG, customization.parseString(CustomizationOption.CRATE_OPTIONS_NAME_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_NAME_LORE)));
        this.setItem(12, new GUIItem(12, Material.NETHERITE_SWORD, customization.parseString(CustomizationOption.CRATE_OPTIONS_KNOCKBACK_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_KNOCKBACK_LORE)));
        this.setItem(14, new GUIItem(14, Material.JUKEBOX, customization.parseString(CustomizationOption.CRATE_OPTIONS_OPENSOUND_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_OPENSOUND_LORE)));
        this.setItem(16, new GUIItem(16, Material.BLAZE_POWDER, customization.parseString(CustomizationOption.CRATE_OPTIONS_ANIMATION_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_ANIMATION_LORE)));
        this.setItem(20, new GUIItem(20, Material.COMMAND_BLOCK, customization.parseString(CustomizationOption.CRATE_OPTIONS_MESSAGE_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_MESSAGE_LORE)));
        this.setItem(22, new GUIItem(22, Material.PAPER, customization.parseString(CustomizationOption.CRATE_OPTIONS_SORT_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_SORT_LORE)));
        this.setItem(24, new GUIItem(24, Material.ARMOR_STAND, customization.parseString(CustomizationOption.CRATE_OPTIONS_HOLOGRAM_NAME), customization.parseString(CustomizationOption.CRATE_OPTIONS_HOLOGRAM_LORE)));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        ItemStack item = clicked.getItemStack();
        ChatState state = ChatState.NONE;

        DynamicFrame frameToOpen = null;

        switch (item.getType()) {
            case SLIME_BALL:
                state = ChatState.CHANGE_CRATE_COOLDOWN;
                break;
            case NETHERITE_SWORD:
                state = ChatState.CHANGE_CRATE_KNOCKBACK;
                break;
            case BLAZE_POWDER:
                frameToOpen = new CrateOptionAnimationFrame(plugin, p, crate);
                break;
            case NAME_TAG:
                state = ChatState.CHANGE_CRATE_NAME;
                break;
            case COMMAND_BLOCK:
                state = ChatState.CHANGE_CRATE_MESSAGE;
                break;
            case JUKEBOX:
                frameToOpen = new CrateOptionSoundFrame(plugin, p, crate);
                break;
            case ARMOR_STAND:
                frameToOpen = new CrateOptionHologramEnabledFrame(plugin, p, crate);
                break;
            case PAPER:
                frameToOpen = new CrateOptionSortFrame(plugin, p, crate);
                break;
            default:
                return;
        }

        if(state != ChatState.NONE) {
            plugin.getManager(ChatManager.class).addPlayer(p, new ChatSession(state, crate));
            plugin.getManager(ChatManager.class).sendNotification(p);
            e.setCancelled(true);
            this.close();
            return;
        }

        e.setCancelled(true);
        this.close();
        frameToOpen.open();
    }

    @Override
    public void previousPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateFrame(plugin, player, crate));
    }
}
