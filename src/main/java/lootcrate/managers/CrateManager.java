package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.enums.*;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import lootcrate.objects.RandomCollection;
import lootcrate.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class CrateManager extends BasicManager {

    private final CrateRepository cacheManager;
    private final MessageManager messageManager;
    private final OptionManager optionManager;
    private final KeyRepository keyCacheManager;

    /**
     * Constructor for CrateManager
     *
     * @param plugin An instance of the plugin
     */
    public CrateManager(LootCrate plugin, CrateRepository cacheManager, MessageManager messageManager, OptionManager optionManager, KeyRepository keyCacheManager) {
        super(plugin);
        this.cacheManager = cacheManager;
        this.messageManager = messageManager;
        this.optionManager = optionManager;
        this.keyCacheManager = keyCacheManager;
    }

    /**
     * Retrieves a crate item within the crate with the id
     *
     * @param crate The crate to be searched
     * @param id    The id to be compared with
     * @return The crate with the same id, or null
     */
    public CrateItem getCrateItemById(Crate crate, int id) {
        for (CrateItem item : crate.getItems()) {
            if (item.getId() == id)
                return item;
        }
        return null;
    }

    /**
     * Retrieves a random CrateItem from the specified crate
     *
     * @param crate The crate wishing to be searched
     * @return A random CrateItem from the crate
     */
    public CrateItem getRandomItem(Crate crate) {
        RandomCollection<String> items = new RandomCollection<String>();

        for (CrateItem item : new ArrayList<>(crate.getItems()))
            items.add(item.getChance(), item);
        return items.next();
    }

    /**
     * Gets a random amount from a crate item
     *
     * @param item The CrateItem whos amount you want
     * @return A random amount between getMinAmount() and getMaxAmount()
     * @see CrateItem#getMaxAmount()
     * @see CrateItem#getMinAmount()
     */
    public int getRandomAmount(CrateItem item) {
        // A misconfigured item (max < min, reachable via the creation wizard's independent
        // min/max screens even though /lootcrate add validates it) used to silently fall
        // back to a fixed 1 with no indication anything was wrong. Swapping the bounds
        // instead still draws a random amount in the range the admin configured, whichever
        // order they set the two values in.
        int min = Math.min(item.getMinAmount(), item.getMaxAmount());
        int max = Math.max(item.getMinAmount(), item.getMaxAmount());
        if (min == max)
            return min;
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    /**
     * Plays crate sound and sends message to player to open crate for
     *
     * @param crate Crate to open
     * @param p Player to open crate for
     */
    public void crateOpenEffects(Crate crate, Player p) {
        // play sound
        Object openSound = crate.getOption(CrateOptionType.OPEN_SOUND).getValue();
        if (openSound != null && !openSound.toString().equalsIgnoreCase("none")) {
            SoundKey sound = SoundUtils.valueOf((String) openSound);
            if (sound != null) {
                int soundVolume = 1;
                if (crate.getOption(CrateOptionType.SOUND_VOLUME) != null)
                    soundVolume = ((Number) crate.getOption(CrateOptionType.SOUND_VOLUME).getValue()).intValue();
                SoundUtils.playSound(p, sound, soundVolume, 1);
            }
        }

        // get message, send it
        if (crate.getOption(CrateOptionType.OPEN_MESSAGE).getValue() != null) {
            if (crate.getOption(CrateOptionType.OPEN_MESSAGE).getValue().toString().equalsIgnoreCase("none"))
                return;
            p.sendMessage(messageManager.getPrefix()
                    + ChatColor.translateAlternateColorCodes('&', crate.getOption(CrateOptionType.OPEN_MESSAGE)
                    .getValue().toString().replace("{crate_name}", crate.getName())));
        }

    }

    public void giveReward(CrateItem crateItem, Player p, String crateName, World originWorld, Crate crate) {
        if (originWorld != null && !p.getWorld().equals(originWorld) && !optionManager.<Boolean>valueOf(Option.ALLOW_REWARD_ON_WORLD_CHANGE)) {
            keyCacheManager.update(p.getUniqueId(), crate);
            messageManager.sendMessage(p, Message.LOOTCRATE_WORLD_CHANGED, null);
            return;
        }

        int rnd = this.getRandomAmount(crateItem);

        if (!crateItem.isDisplay()) {
            // clone(): crateItem.getItem() is the shared instance cached for this reward -
            // handing it to addItem() N times would let Bukkit mutate the cached stack.
            // Leftover items that don't fit are dropped at the player's feet instead of lost.
            for (int i = 0; i < rnd; i++) {
                Map<Integer, ItemStack> leftover = p.getInventory().addItem(crateItem.getItem().clone());
                for (ItemStack notAdded : leftover.values())
                    p.getWorld().dropItemNaturally(p.getLocation(), notAdded);
            }
        }

        int i = 1;

        for (String cmd : crateItem.getCommands()) {
            if (optionManager.<Boolean>valueOf(Option.DISPATCH_COMMAND_ITEM_AMOUNT))
                i = rnd;
            for (int j = 0; j < i; j++)
                Bukkit.dispatchCommand(this.getPlugin().getServer().getConsoleSender(), cmd
                        .replace("{player}", p.getName())
                        .replace("{amount}", rnd + "")
                        .replace("{reward}", sanitizeForCommand(
                                (crateItem.getItem().getItemMeta() != null && crateItem.getItem().getItemMeta().hasDisplayName())
                                        ? crateItem.getItem().getItemMeta().getDisplayName()
                                        : crateItem.getItem().getType().toString()
                        ))
                        .replace("{crate_name}", crateName)
                );
        }

    }

    /**
     * Reward commands are dispatched to the console with the item's display name spliced
     * in via {reward} - the display name is fully admin-controllable (color codes, spaces,
     * arbitrary text) and could otherwise carry extra whitespace/newlines/control characters
     * into a console command template (e.g. a permission-grant command), effectively
     * injecting unintended arguments. Strips color codes and control/line-break characters
     * before substitution; does not restrict which characters a display name can contain.
     */
    private String sanitizeForCommand(String text) {
        return ChatColor.stripColor(text).replaceAll("[\\p{Cntrl}]", "").trim();
    }

    public void addDefaultOptions(Crate crate) {

        String[] lines =
                {"{crate_name}", "&8Right-Click&7 to Unlock", "&8Left-Click&7 to View"};

        crate.addOption(CrateOptionType.KNOCK_BACK, 1.0D);
        crate.addOption(CrateOptionType.COOLDOWN, 0);
        crate.addOption(CrateOptionType.ANIMATION_STYLE, AnimationStyle.RANDOM_GLASS.toString());
        crate.addOption(CrateOptionType.SORT_TYPE, SortType.CHANCE.toString());
        crate.addOption(CrateOptionType.DISPLAY_CHANCES, true);
        crate.addOption(CrateOptionType.OPEN_SOUND, "ui.toast.challenge_complete");
        crate.addOption(CrateOptionType.OPEN_MESSAGE, "&fYou have opened &e{crate_name}&f.");
        crate.addOption(CrateOptionType.HOLOGRAM_ENABLED, true);
        crate.addOption(CrateOptionType.HOLOGRAM_LINES, Arrays.asList(lines));
        crate.addOption(CrateOptionType.HOLOGRAM_OFFSET_X, 0.5D);
        crate.addOption(CrateOptionType.HOLOGRAM_OFFSET_Y, 1.8D);
        crate.addOption(CrateOptionType.HOLOGRAM_OFFSET_Z, 0.5D);
    }

    public Crate getCrateFromItemID(int id)
    {
        List<Crate> crates = cacheManager.getCache();
        for(Crate crate : crates)
            for(CrateItem item : crate.getItems())
                if(item.getId() == id) return crate;
        return null;
    }

    @Override
    public void enable() {

    }

    @Override
    public void disable() {

    }
}
