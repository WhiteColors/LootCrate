package lootcrate.events.listeners;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.*;
import lootcrate.events.custom.CrateAccessEvent;
import lootcrate.events.custom.CrateOpenEvent;
import lootcrate.events.custom.CrateViewEvent;
import lootcrate.gui.frames.CrateViewFrame;
import lootcrate.gui.frames.animations.CrateCSGOAnimationFrame;
import lootcrate.gui.frames.animations.CrateRandomGlassAnimationFrame;
import lootcrate.gui.frames.animations.CrateRemovingItemAnimationFrame;
import lootcrate.gui.frames.creation.items.CrateItemCreationCommandsFrame;
import lootcrate.gui.frames.menu.CrateFrame;
import lootcrate.gui.frames.menu.CrateMainMenuFrame;
import lootcrate.gui.frames.menu.option.CrateOptionMainMenuFrame;
import lootcrate.gui.builder.DynamicAnimatedFrame;
import lootcrate.managers.*;
import lootcrate.objects.ChatSession;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateOption;
import lootcrate.utils.CommandUtils;
import lootcrate.utils.InventoryUtils;
import lootcrate.utils.ObjUtils;
import lootcrate.utils.PlayerUtils;
import lootcrate.utils.SoundUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class CrateEventListener implements Listener {
    private final LootCrate plugin;
    private final CooldownManager cooldownManager;
    private final OptionManager optionManager;
    private final UpdateManager updateManager;
    private final MessageManager messageManager;
    private final KeyRepository keyCacheManager;
    private final CrateManager crateManager;
    private final ChatManager chatManager;
    private final InventoryManager inventoryManager;
    private final CrateRepository cacheManager;

    public CrateEventListener(LootCrate plugin) {
        this.plugin = plugin;
        this.cooldownManager = plugin.getManager(CooldownManager.class);
        this.optionManager = plugin.getManager(OptionManager.class);
        this.updateManager = plugin.getManager(UpdateManager.class);
        this.messageManager = plugin.getManager(MessageManager.class);
        this.keyCacheManager = plugin.getManager(KeyRepository.class);
        this.crateManager = plugin.getManager(CrateManager.class);
        this.chatManager = plugin.getManager(ChatManager.class);
        this.inventoryManager = plugin.getManager(InventoryManager.class);
        this.cacheManager = plugin.getManager(CrateRepository.class);
    }

    @EventHandler
    public void onAccess(CrateAccessEvent e) {
        Player p = e.getPlayer();
        Crate crate = e.getCrate();
        Action action = e.getAction();

        if (!CommandUtils.hasCratePermission(crate, p)) {
            messageManager.sendMessage(p, Message.NO_PERMISSION_LOOTCRATE_INTERACT,
                    ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName()));
            return;
        }

        if (action == Action.LEFT_CLICK_BLOCK) {
            CrateViewEvent event = new CrateViewEvent(crate, p, e.getLocation());
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled())
                e.setCancelled(true);
        }

        if (action == Action.RIGHT_CLICK_BLOCK) {
            CrateOpenEvent event = new CrateOpenEvent(crate, p, e.getLocation());
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled())
                e.setCancelled(true);
        }

    }

    @EventHandler
    public void onOpen(CrateOpenEvent e) {
        Player p = e.getPlayer();
        Crate crate = e.getCrate();
        ItemStack item = p.getInventory().getItemInMainHand();

        if ((boolean) optionManager.valueOf(Option.ALLOW_VIRTUAL_KEYS) && keyCacheManager.contains(p.getUniqueId(), crate)) {
            if(isCooldownInEffect(crate, p)) return;
            keyCacheManager.remove(p.getUniqueId(), crate);
            openCrate(crate, p);
            return;
        }

        if (crate.getKey() == null || crate.getKey().getItem() == null || item == null) {
            messageManager.sendMessage(p, Message.LOOTCRATE_INCORRECT_KEY,
                    ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.CRATE_ID, crate.getId() + ""));
            PlayerUtils.knockBackPlayer(crate, p);
            return;
        }

        if (!item.getType().equals(crate.getKey().getItem().getType()) || !ObjUtils.doKeysMatch(plugin, item, crate)) {
            messageManager.sendMessage(p, Message.LOOTCRATE_INCORRECT_KEY,
                    ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName()));
            PlayerUtils.knockBackPlayer(crate, p);
            return;
        }

        if(isCooldownInEffect(crate, p)) return;

        if (InventoryUtils.isFull(p.getInventory())) {
            messageManager.sendMessage(p, Message.INVENTORY_FULL, null);
            return;
        }

        p.getInventory().getItemInMainHand().setAmount(item.getAmount() - 1);
        p.updateInventory();
        openCrate(crate, p);
    }

    private void openCrate(Crate crate, Player p) {
        // No item has a positive chance: nothing to draw, so refuse before any
        // cooldown/animation is triggered (see RandomCollection#next()).
        if (crate.getItems().stream().noneMatch(item -> item.getChance() > 0)) {
            messageManager.sendMessage(p, Message.LOOTCRATE_HAS_NO_ITEMS,
                    ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName()));
            return;
        }

        crateManager.crateOpenEffects(crate, p);
        cooldownManager.addCooldown(p.getUniqueId(), crate);
        openAnimation(crate, p);
    }

    private boolean isCooldownInEffect(Crate crate, Player p) {
        if(CommandUtils.hasCooldownOverride(crate, p)) return false;
        if(!cooldownManager.canOpen(p.getUniqueId(), crate)) {
            messageManager.sendMessage(p, Message.LOOTCRATE_COOLDOWN_IN_EFFECT,
                    ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.TIME, cooldownManager.timeLeft(p.getUniqueId(), crate) + ""));
            return true;
        }
        return false;
    }

    private void openAnimation(Crate crate, Player p) {
        DynamicAnimatedFrame frame = null;
        CrateOption opt = crate.getOption(CrateOptionType.ANIMATION_STYLE);
        AnimationStyle type = AnimationStyle.valueOf((String) opt.getValue());
        switch (type) {
            case CSGO:
                frame = new CrateCSGOAnimationFrame(plugin, p, crate);
                break;
            case REMOVING_ITEM:
                frame = new CrateRemovingItemAnimationFrame(plugin, p, crate);
                break;
            case NONE:
                crateManager.giveReward(crateManager.getRandomItem(crate), p, crate.getName(), p.getWorld(), crate);
                return;
            default:
                frame = new CrateRandomGlassAnimationFrame(plugin, p, crate);
                break;

        }

        inventoryManager.openFrame(p, frame);

        frame.showAnimation();
    }

    @EventHandler
    public void onView(CrateViewEvent e) {
        CrateViewFrame frame = new CrateViewFrame(plugin, e.getPlayer(), e.getCrate());
        frame.open();

    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        if (optionManager.<Boolean>valueOf(Option.JOIN_KEY_NOTIFICATION)){
            if(!keyCacheManager.hasKeys(p.getUniqueId()))
                return;
            List<Crate> keyCrates = keyCacheManager.getCratesByUUID(p.getUniqueId());
            if(keyCrates.isEmpty()) return;
            messageManager.sendMessage(p, Message.JOIN_KEY_NOTIFICATION,  ImmutableMap.of(Placeholder.KEY_AMOUNT, keyCrates.size() + ""));
        }

        if (!p.hasPermission(Permission.LOOTCRATE_UPDATE_NOTIFICATION.getKey()))
            return;

        if (optionManager.<Boolean>valueOf(Option.ADMIN_NOTIFICATIONS))
            updateManager.sendNotificationPlayer(p);

    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();

        if (!chatManager.hasState(p))
            return;

        ChatSession session = chatManager.getSession(p);
        ChatState state = session.getState();
        Crate crate = session.getCrate();
        Crate finalCrate;

        switch (state) {
            case CHANGE_CRATE_NAME:
                if (cancelAction(e, p, crate)) break;
                crate.setName(ChatColor.translateAlternateColorCodes('&', e.getMessage()));
                messageManager.sendMessage(p, Message.LOOTCRATE_NAME_CHANGED, ImmutableMap.of(Placeholder.CRATE_NAME, ChatColor.translateAlternateColorCodes('&', e.getMessage())));
                break;
            case CHANGE_CRATE_MESSAGE:
                if (cancelAction(e, p, crate)) break;
                crate.setOption(new CrateOption(CrateOptionType.OPEN_MESSAGE,
                        ChatColor.translateAlternateColorCodes('&', e.getMessage())));
                messageManager.sendMessage(p, Message.LOOTCRATE_MESSAGE_CHANGED, ImmutableMap.of(Placeholder.MESSAGE, ChatColor.translateAlternateColorCodes('&', e.getMessage())));
                break;
            case CHANGE_CRATE_SOUND:
                SoundKey sound = SoundKey.fromKey(e.getMessage());
                if (sound == null)
                    return;
                crate.setOption(new CrateOption(CrateOptionType.OPEN_SOUND, sound.getKey()));
                SoundUtils.playSound(p, sound, 1, 1);
                messageManager.sendMessage(p, Message.LOOTCRATE_SOUND_CHANGED, ImmutableMap.of(Placeholder.SOUND_NAME, sound.getKey()));
                break;
            case CREATE_CRATE_NAME:
                if(e.getMessage().equalsIgnoreCase("cancel")){
                    messageManager.sendMessage(p, Message.LOOTCRATE_ACTION_CANCELED, null);
                    Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateMainMenuFrame(plugin, p)));
                    break;
                }
                crate = new Crate(ChatColor.translateAlternateColorCodes('&', e.getMessage()));
                crate.setId(cacheManager.nextCrateId());
                crateManager.addDefaultOptions(crate);
                cacheManager.update(crate);
                finalCrate = crate;
                Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateFrame(plugin, p, finalCrate)));
                break;
            case ADD_ITEM_COMMAND:
                if(e.getMessage().equalsIgnoreCase("cancel")){
                    messageManager.sendMessage(p, Message.LOOTCRATE_ACTION_CANCELED, null);
                    Crate finalCrate1 = crate;
                    Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateItemCreationCommandsFrame(plugin, p, finalCrate1, session.getCrateItem())));
                    break;
                }
                session.getCrateItem().getCommands().add(e.getMessage());
                crate.replaceItem(session.getCrateItem());
                cacheManager.update(crate);
                finalCrate = crate;
                Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateItemCreationCommandsFrame(plugin, e.getPlayer(), finalCrate, session.getCrateItem())));
                break;
            case CHANGE_CRATE_KNOCKBACK:
                if (cancelAction(e, p, crate)) break;
                double amt;
                try {
                    amt = Double.parseDouble(e.getMessage());
                } catch (NumberFormatException exception) {
                    messageManager.sendMessage(p, Message.LOOTCRATE_KNOCKBACK_NOT_CHANGED, ImmutableMap.of(Placeholder.KNOCKBACK, e.getMessage()));
                    break;
                }
                if(amt < 0 || amt > 20d) {
                    messageManager.sendMessage(p, Message.LOOTCRATE_KNOCKBACK_NOT_CHANGED, ImmutableMap.of(Placeholder.KNOCKBACK, String.valueOf(amt)));
                    break;
                }
                crate.setOption(new CrateOption(CrateOptionType.KNOCK_BACK, amt));
                messageManager.sendMessage(p, Message.LOOTCRATE_KNOCKBACK_CHANGED, ImmutableMap.of(Placeholder.KNOCKBACK, String.valueOf(amt)));
                break;
            case CHANGE_CRATE_COOLDOWN:
                if(e.getMessage().equalsIgnoreCase("cancel")){
                    messageManager.sendMessage(p, Message.LOOTCRATE_ACTION_CANCELED, null);
                    Crate finalCrate1 = crate;
                    Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateFrame(plugin, p, finalCrate1)));
                    break;
                }
                int amount;
                try {
                    amount = Integer.parseInt(e.getMessage());
                } catch (NumberFormatException exception) {
                    messageManager.sendMessage(p, Message.LOOTCRATE_COOLDOWN_NOT_CHANGED, ImmutableMap.of(Placeholder.COOLDOWN, e.getMessage()));
                    break;
                }
                crate.setOption(new CrateOption(CrateOptionType.COOLDOWN, amount));
                messageManager.sendMessage(p, Message.LOOTCRATE_COOLDOWN_CHANGED, ImmutableMap.of(Placeholder.COOLDOWN, String.valueOf(amount)));
                break;
            default:
                return;
        }

        e.setCancelled(true);
        if(crate != null) cacheManager.update(crate);
        chatManager.removePlayer(p);

    }

    private boolean cancelAction(AsyncPlayerChatEvent e, Player p, Crate crate) {
        if(e.getMessage().equalsIgnoreCase("cancel")){
            messageManager.sendMessage(p, Message.LOOTCRATE_ACTION_CANCELED, null);
            Bukkit.getScheduler().runTask(plugin, () -> inventoryManager.openFrame(p, new CrateOptionMainMenuFrame(plugin, p, crate)));
            return true;
        }
        return false;
    }

    @EventHandler
    public void onPlayerInteractEvent(PlayerInteractEvent e) {
        Player p = e.getPlayer();

        if (e.getAction() != Action.RIGHT_CLICK_BLOCK && e.getAction() != Action.LEFT_CLICK_BLOCK)
            return;
        if (e.getHand() != EquipmentSlot.HAND)
            return;

        Location clickedBlockLocation = e.getClickedBlock().getLocation();

        if (!isCrate(clickedBlockLocation)) {
            if (ObjUtils.isKey(plugin, p.getInventory().getItemInMainHand())) {
                e.setCancelled(true);
                messageManager.sendMessage(p, Message.CANNOT_PLACE_LOOTKEY, null);
                return;
            }
            return;
        }

        e.setCancelled(true);

        Crate crate = cacheManager.getByLocation(clickedBlockLocation);

        CrateAccessEvent event = new CrateAccessEvent(crate, p, clickedBlockLocation, e.getAction());
        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled())
            e.setCancelled(true);

    }

    private boolean isCrate(Location l) {
        return cacheManager.getByLocation(l) != null;
    }

}
