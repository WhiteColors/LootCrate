package lootcrate.gui.frames.menu.option;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.*;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.items.GUIItem;
import lootcrate.managers.CrateRepository;
import lootcrate.managers.CustomizationManager;
import lootcrate.managers.MessageManager;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateOption;
import lootcrate.utils.ItemUtils;
import lootcrate.utils.SoundUtils;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class CrateOptionSoundFrame extends DynamicFrame {

    private static final SoundKey DEFAULT_SOUND = SoundKey.fromKey("ui.toast.challenge_complete");
    private final Crate crate;
    private final List<SoundKey> soundList;

    public CrateOptionSoundFrame(LootCrate plugin, Player p, Crate crate) {
        super(plugin, p, crate.getName(), 45);
        this.crate = crate;
        this.shiftClickAllowed = true;
        this.soundList = SoundKey.values()
                .stream()
                .sorted(Comparator.comparing(SoundKey::getKey))
                .collect(Collectors.toList());

        generateFrame();
        generateNavigation();
    }

    @Override
    public void generateFrame() {
        fillBackground(Material.WHITE_STAINED_GLASS_PANE);
        fillPage(0);
    }

    // methods

    public void fillBackground(Material m) {
        for (int i = 0; i < getInventory().getSize(); i++) {
            this.setItem(i, new GUIItem(i, m));
        }
    }

    // events

    @Override
    public void onItemClick(InventoryClickEvent e, GUIItem clicked) {
        if (clicked == null) return;

        Player p = (Player) e.getWhoClicked();
        ItemStack item = clicked.getItemStack();

        if(item.getType() != Material.MUSIC_DISC_FAR) return;

        InventoryAction action = e.getAction();
       // if(!action.equals(InventoryAction.PICKUP_ONE) && !action.equals(InventoryAction.MOVE_TO_OTHER_INVENTORY)) return;

        SoundKey sound = SoundUtils.valueOf(ChatColor.stripColor(ItemUtils.getOrCreateItemMeta(clicked.getItemStack()).getDisplayName().toLowerCase()));

        if (sound == null) {
            e.setCancelled(true);
            return;
        }

        if(action.equals(InventoryAction.PICKUP_ALL))
        {
            p.stopAllSounds();
            SoundUtils.playSound(p, sound, 10, 10);
        }

        if(action.equals(InventoryAction.PICKUP_HALF) || action.equals(InventoryAction.MOVE_TO_OTHER_INVENTORY))
        {
            crate.setOption(new CrateOption(CrateOptionType.OPEN_SOUND, sound.getKey()));
            e.setCancelled(true);
            plugin.getManager(CrateRepository.class).update(crate);
            this.close();
            new CrateOptionMainMenuFrame(plugin, p, crate).open();
            plugin.getManager(MessageManager.class).sendMessage(p, Message.LOOTCRATE_SOUND_CHANGED, ImmutableMap.of(Placeholder.SOUND_NAME, sound.getKey()));
        }
        e.setCancelled(true);
    }

    @Override
    protected int totalItemCount() {
        return soundList.size();
    }

    @Override
    protected void fillPage(int itemIndex) {
        for (int index = 0; index < getUsableSize() && itemIndex < soundList.size(); index++, itemIndex++)
            this.setItem(index, createGUIItem(index, itemIndex));
    }

    @Override
    protected void onBackFromFirstPage() {
        this.close();
        new CrateOptionMainMenuFrame(plugin, player, crate).open();
    }

    private SoundKey getCurrentSound()
    {
        if(crate.getOption(CrateOptionType.OPEN_SOUND).getValue() == null) return DEFAULT_SOUND;
        SoundKey sound = SoundUtils.valueOf((String) crate.getOption(CrateOptionType.OPEN_SOUND).getValue());
        return sound != null ? sound : DEFAULT_SOUND;
    }

    private GUIItem createGUIItem(int index, int itemIndex) {
        SoundKey sound = soundList.get(itemIndex);
        String soundKey = sound.getKey();

        GUIItem item = new GUIItem(index, Material.MUSIC_DISC_FAR, ChatColor.GOLD + soundKey, " ",
                plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.CRATE_SOUND_LEFT_CLICK_ACTION),
                plugin.getManager(CustomizationManager.class).parseString(CustomizationOption.CRATE_SOUND_SHIFT_LEFT_CLICK_ACTION));

        if (getCurrentSound().equals(sound))
            item.setGlowing(true);

        return item;
    }


}
