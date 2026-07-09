package lootcrate.gui.frames.menu.option;

import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.CustomizationOption;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.CustomizationManager;
import lootcrate.managers.HologramManager;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateOption;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class CrateOptionHologramEnabledFrame extends DynamicFrame {
    private final HologramManager hologramManager;
    private final Crate crate;
    private final GUIItem enabled;
    private final GUIItem disabled;
    private List<Sound> soundList;

    public CrateOptionHologramEnabledFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 45);
        this.crate = crate;
        CustomizationManager customization = plugin.getManager(CustomizationManager.class);
        enabled = new GUIItem(13, Material.NAME_TAG,
                customization.parseString(CustomizationOption.CRATE_HOLOGRAM_VISIBLE_NAME),
                customization.parseString(CustomizationOption.CRATE_HOLOGRAM_ENABLED));
        disabled = new GUIItem(13, Material.NAME_TAG,
                customization.parseString(CustomizationOption.CRATE_HOLOGRAM_VISIBLE_NAME),
                customization.parseString(CustomizationOption.CRATE_HOLOGRAM_DISABLED));
        this.enabled.setGlowing(true);
        this.hologramManager = plugin.getHoloManager();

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
        if(plugin.getHoloManager() == null)
        {
            fillBackground(Material.GRAY_STAINED_GLASS_PANE);
            this.setItem(13, new GUIItem(13, Material.RED_BANNER, ChatColor.RED + "Holograms Disabled",
                    ChatColor.DARK_GRAY + "No Hologram Plugin Found"));
            return;
        }

        if(isHologramEnabled())
            this.setItem(13, enabled);
        else
            this.setItem(13, disabled);

        CustomizationManager customization = plugin.getManager(CustomizationManager.class);
        this.setItem(20, new GUIItem(20, Material.SLIME_BALL, customization.parseString(CustomizationOption.CRATE_HOLOGRAM_ENABLE)));
        this.setItem(24, new GUIItem(24, Material.FIRE_CHARGE, customization.parseString(CustomizationOption.CRATE_HOLOGRAM_DISABLE)));
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        ItemStack item = clicked.getItemStack();

        switch (item.getType()) {
            case SLIME_BALL:
                crate.setOption(new CrateOption(CrateOptionType.HOLOGRAM_ENABLED, true));
                plugin.getManager(CrateRepository.class).update(crate);
                plugin.getHoloManager().reloadForCrate(crate);
                fillOptions();
                break;
            case FIRE_CHARGE:
                crate.setOption(new CrateOption(CrateOptionType.HOLOGRAM_ENABLED, false));
                plugin.getManager(CrateRepository.class).update(crate);
                plugin.getHoloManager().reloadForCrate(crate);
                fillOptions();
                break;
            default:
                break;
        }

        e.setCancelled(true);
    }

    @Override
    public void previousPage() {
        this.closeFrame(player, this);
        this.openFrame(player, new CrateOptionMainMenuFrame(plugin, player, crate));
        return;
    }

    private boolean isHologramEnabled()
    {
        return (boolean) crate.getOption(CrateOptionType.HOLOGRAM_ENABLED).getValue();
    }
}
