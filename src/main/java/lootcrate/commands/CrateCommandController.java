package lootcrate.commands;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.*;
import lootcrate.gui.frames.CrateViewFrame;
import lootcrate.gui.frames.KeyViewFrame;
import lootcrate.gui.builder.DynamicFrame;
import lootcrate.gui.frames.menu.CrateFrame;
import lootcrate.gui.frames.menu.CrateMainMenuFrame;
import lootcrate.gui.frames.menu.option.CrateOptionMainMenuFrame;
import lootcrate.managers.*;
import lootcrate.objects.Crate;
import lootcrate.objects.CrateItem;
import lootcrate.objects.CrateKey;
import lootcrate.objects.CrateOption;
import lootcrate.utils.CommandUtils;
import lootcrate.utils.InventoryUtils;
import lootcrate.utils.ItemUtils;
import lootcrate.utils.ObjUtils;
import lootcrate.utils.TabUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Single dispatcher for the "/lootcrate" command, keyed on args[0]. Each subcommand's
 * logic lives in its own private method below.
 */
public class CrateCommandController extends Command {

    private final LootCrate plugin;
    private String[] args;
    private CommandSender sender;

    private final CrateManager crateManager;
    private final CrateRepository cacheManager;
    private final MessageManager messageManager;
    private final OptionManager optionManager;
    private final InventoryManager inventoryManager;
    private final KeyRepository keyCacheManager;

    /**
     * Single source of truth for the subcommand table: which permission gates it (null =
     * no dedicated permission node, e.g. "reload"/"version" only check their own inline),
     * and its run/tab handlers. Replaces three separately-maintained switches (execute,
     * tab-dispatch, and the args.length==1 permission listing), which could silently drift
     * out of sync with each other as subcommands were added.
     */
    private record Sub(Permission permission, Runnable run, Supplier<List<String>> tab) {
    }

    private final Map<String, Sub> subs = new LinkedHashMap<>();

    public CrateCommandController(LootCrate plugin) {
        this.plugin = plugin;

        this.crateManager = plugin.getManager(CrateManager.class);
        this.cacheManager = plugin.getManager(CrateRepository.class);
        this.messageManager = plugin.getManager(MessageManager.class);
        this.optionManager = plugin.getManager(OptionManager.class);
        this.inventoryManager = plugin.getManager(InventoryManager.class);
        this.keyCacheManager = plugin.getManager(KeyRepository.class);

        registerSubcommands();
    }

    private void registerSubcommands() {
        subs.put("create", new Sub(Permission.COMMAND_LOOTCRATE_CREATE, this::runCreate, this::tabCreate));
        subs.put("delete", new Sub(Permission.COMMAND_LOOTCRATE_DELETE, this::runDelete, this::tabDelete));
        subs.put("add", new Sub(Permission.COMMAND_LOOTCRATE_ADD, this::runAdd, this::tabAdd));
        subs.put("remove", new Sub(Permission.COMMAND_LOOTCRATE_REMOVE, this::runRemove, this::tabRemove));
        subs.put("set", new Sub(Permission.COMMAND_LOOTCRATE_SET, this::runSet, this::tabSet));
        subs.put("unset", new Sub(Permission.COMMAND_LOOTCRATE_SET, this::runUnset, this::tabUnset));
        subs.put("give", new Sub(Permission.COMMAND_LOOTCRATE_GIVE, this::runGive, this::tabGive));
        subs.put("key", new Sub(Permission.COMMAND_LOOTCRATE_KEY, this::runKey, this::tabKey));
        subs.put("items", new Sub(Permission.COMMAND_LOOTCRATE_ITEMS, this::runItems, this::tabItems));
        subs.put("list", new Sub(Permission.COMMAND_LOOTCRATE_LIST, this::runList, this::tabList));
        subs.put("command", new Sub(Permission.COMMAND_LOOTCRATE_COMMAND, this::runCommand, this::tabCommand));
        subs.put("reload", new Sub(Permission.COMMAND_LOOTCRATE_RELOAD, this::runReload, this::tabReload));
        subs.put("displaychances", new Sub(Permission.COMMAND_LOOTCRATE_DISPLAYCHANCES, this::runDisplayChances, this::tabDisplayChances));
        subs.put("version", new Sub(Permission.COMMAND_LOOTCRATE_VERSION, this::runVersion, this::tabVersion));
        subs.put("gui", new Sub(Permission.COMMAND_LOOTCRATE_GUI, this::runGui, this::tabGui));
        subs.put("option", new Sub(Permission.COMMAND_LOOTCRATE_GUI, this::runOption, this::tabOption));
        subs.put("preview", new Sub(Permission.COMMAND_LOOTCRATE_PREVIEW, this::runPreview, this::tabPreview));
        subs.put("claim", new Sub(Permission.COMMAND_LOOTCRATE_CLAIM, this::runClaim, this::tabClaim));
    }

    /**
     * Entry point used by CommandManager: one controller instance is reused across
     * executions (Bukkit commands run on the main thread only).
     */
    public void execute(CommandSender sender, String[] args) {
        this.sender = sender;
        this.args = args;
        executeCommand();
    }

    public List<String> tabComplete(CommandSender sender, String[] args) {
        this.sender = sender;
        this.args = args;
        return runTabComplete();
    }

    @Override
    public void executeCommand() {

        if (args.length == 0) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_BASIC_USAGE, null);
            return;
        }

        Sub sub = subs.get(args[0].toLowerCase());
        if (sub == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_BASIC_USAGE, null);
            return;
        }
        sub.run().run();
    }

    @Override
    public List<String> runTabComplete() {
        if (args.length == 1) {
            List<String> list = new LinkedList<String>();
            for (Map.Entry<String, Sub> entry : subs.entrySet())
                if (hasPermission(sender, entry.getValue().permission()))
                    list.add(entry.getKey());
            return list;
        }

        Sub sub = subs.get(args[0].toLowerCase());
        return sub != null ? sub.tab().get() : new LinkedList<String>();
    }

    public boolean hasPermission(CommandSender sender, Permission permission) {
        return this.hasPermission(sender, Permission.COMMAND_LOOTCRATE_ADMIN, permission);
    }

    private boolean testPermissions(Permission... perm) {
        if (!hasAny(perm)) {
            messageManager.sendMessage(sender, Message.NO_PERMISSION_COMMAND, null);
            return false;
        }
        return true;
    }

    private boolean hasAny(Permission... perm) {
        return perm == null || hasPermission(sender, null, perm);
    }

    private boolean testPlayer() {
        if (!(sender instanceof Player)) {
            messageManager.sendMessage(sender, Message.MUST_BE_PLAYER, null);
            return true;
        }
        return false;
    }

    // add

    private void runAdd() {
        if (testPlayer())
            return;

        Player p = (Player) sender;
        ItemStack mainHandItem = p.getInventory().getItemInMainHand();

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_ADD, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 5) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ADD_USAGE, null);
            return;
        }
        if (mainHandItem.getType() == Material.AIR) {
            messageManager.sendMessage(sender, Message.MUST_HOLD_ITEM, null);
            return;
        }

        if (CommandUtils.tryParse(args[2]) == null || CommandUtils.tryParse(args[3]) == null
                || CommandUtils.tryParseDouble(args[4]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ADD_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        int min = CommandUtils.tryParse(args[2]);
        int max = CommandUtils.tryParse(args[3]);
        double chance = CommandUtils.tryParseDouble(args[4]);

        if (min < 0 || max < 0 || min > max) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ADD_MINMAX, null);
            return;
        }

        CrateItem item = new CrateItem(mainHandItem, min, max, chance,
                Boolean.parseBoolean(args[5]), null);
        crate.addItem(item);
        cacheManager.update(crate);
        cacheManager.reload();
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ADD_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_ID, "" + crate.getId(), Placeholder.CRATE_NAME, crate.getName(),
                        Placeholder.ITEM_TYPE, "" + item.getItem().getType(), Placeholder.ITEM_ID, "" + item.getId(),
                        Placeholder.ITEM_NAME, "" + ItemUtils.getOrCreateItemMeta(item.getItem()).getDisplayName()));
    }

    private List<String> tabAdd() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_ADD, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 3)
            list.add("[MinimumAmount]");
        if (args.length == 4)
            list.add("[MaximumAmount]");
        if (args.length == 5)
            list.add("[Chance]");
        if (args.length == 6) {
            list.add("[Is Display]");
            list.add(ChatColor.stripColor(messageManager.parseMessage(Message.LOOTCRATE_COMMAND_ADD_HINT, null)));
            list.add("true");
            list.add("false");
        }

        return list;
    }

    // claim

    private void runClaim() {
        if (testPlayer())
            return;
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_CLAIM, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        Player p = (Player) sender;

        inventoryManager.openFrame(p, new KeyViewFrame(plugin, p));
    }

    private List<String> tabClaim() {
        return new LinkedList<String>();
    }

    // command

    private void runCommand() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_COMMAND, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 3) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_COMMAND_USAGE, null);
            return;
        }

        if (CommandUtils.tryParse(args[1]) == null || CommandUtils.tryParse(args[2]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_COMMAND_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        CrateItem item = crateManager.getCrateItemById(crate, Integer.parseInt(args[2]));
        if (item == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_ITEM_NOT_FOUND,
                    ImmutableMap.of(Placeholder.ITEM_ID, "" + CommandUtils.tryParse(args[2])));
            return;
        }
        String command = CommandUtils.builder(args, 3);
        item.getCommands().add(command);
        crate.replaceItem(item);
        cacheManager.update(crate);
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_COMMAND_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_ID, "" + crate.getId(), Placeholder.CRATE_NAME, crate.getName(),
                        Placeholder.ITEM_ID, "" + item.getId(), Placeholder.ITEM_TYPE, "" + item.getItem().getType(),
                        Placeholder.ITEM_NAME, ItemUtils.getOrCreateItemMeta(item.getItem()).getDisplayName()));
    }

    private List<String> tabCommand() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_COMMAND, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 3) {
            if (CommandUtils.tryParse(args[1]) == null) {
                list.add("Invalid Crate");
                return list;
            }
            list.add("[ItemID]");
            TabUtils.addCrateItemsToListFromID(list, cacheManager, Integer.parseInt(args[1]));
        }
        if (args.length == 4)
            list.add("[Command] - Use {player} as placeholder");
        return list;
    }

    // create

    private void runCreate() {

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_CREATE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_CREATE_USAGE, null);
            return;
        }

        Crate crate = new Crate(CommandUtils.builder(args, 1));
        crate.setId(cacheManager.nextCrateId());
        crateManager.addDefaultOptions(crate);
        cacheManager.update(crate);

        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_CREATE_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.CRATE_ID, "" + crate.getId()));
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_CREATE_PERMISSIONS,
                ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.CRATE_ID, "" + crate.getId()));
    }

    private List<String> tabCreate() {
        List<String> list = new LinkedList<String>();
        if (args.length == 2)
            list.add("[CrateName]");
        return list;
    }

    // delete

    private void runDelete() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_DELETE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_DELETE_USAGE, null);
            return;
        }
        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        if (plugin.getHoloManager() != null)
            for (Location l : cacheManager.getCrateLocations(crate))
                plugin.getHoloManager().removeHologramAt(l);
        cacheManager.removeCrateLocation(crate);
        cacheManager.remove(crate);
        cacheManager.save();
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_DELETE_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.CRATE_ID, "" + crate.getId()));
    }

    private List<String> tabDelete() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_DELETE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        return list;
    }

    // displaychances

    private void runDisplayChances() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_DISPLAYCHANCES, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_DISPLAY_USAGE, null);
            return;
        }

        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_DISPLAY_USAGE, null);
            return;
        }
        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }

        crate.setOption(new CrateOption(CrateOptionType.DISPLAY_CHANCES, Boolean.parseBoolean(args[2])));
        cacheManager.update(crate);
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_DISPLAY_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_ID, "" + crate.getId(), Placeholder.CRATE_NAME, crate.getName(),
                        Placeholder.VALUE, Boolean.parseBoolean(args[2]) + ""));
    }

    private List<String> tabDisplayChances() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_DISPLAYCHANCES, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 3) {
            list.add("[Will Display Chances]");
            list.add("true");
            list.add("false");
        }
        return list;
    }

    // give

    private void runGive() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_GIVE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length < 3) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_GIVE_USAGE, null);
            return;
        }
        Player player = null;
        if (Bukkit.getPlayer(args[1]) == null) {
            if (!args[1].equalsIgnoreCase("all")) {
                messageManager.sendMessage(sender, Message.PLAYER_NOT_FOUND,
                        ImmutableMap.of(Placeholder.PLAYER_NAME, args[1]));
                return;
            }
        } else
            player = Bukkit.getPlayer(args[1]);

        if (CommandUtils.tryParse(args[2]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_GIVE_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[2]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[2])));
            return;
        }

        if (crate.getKey() == null || crate.getKey().getItem() == null) {
            messageManager.sendMessage(sender, Message.KEY_NOT_FOUND, ImmutableMap.of(Placeholder.CRATE_ID,
                    "" + CommandUtils.tryParse(args[2]), Placeholder.CRATE_NAME, "" + crate.getName()));
            return;
        }

        //IF amount is specified
        if (args.length == 4) {
            if (CommandUtils.tryParse(args[3]) == null) {
                messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_GIVE_USAGE, null);
                return;
            }

            for (int i = Integer.parseInt(args[3]); i > 0; i--) {
                if (player == null) giveAllKey(crate);
                else giveKey(player, crate);
            }
            sendGiveMessage(player, crate, Integer.parseInt(args[3]));

        } else {
            if (player == null) giveAllKey(crate);
            else giveKey(player, crate);
            sendGiveMessage(player, crate, 1);
        }
    }

    private List<String> tabGive() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_GIVE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            for (Player pl : Bukkit.getOnlinePlayers())
                list.add(pl.getName());
            list.add("all");
        }
        if (args.length == 3) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 4)
            list.add("(Amount)");
        return list;
    }

    private void giveKey(Player p, Crate crate) {
        distributeCrateKey(crate, p);
    }

    private void giveAllKey(Crate crate) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            distributeCrateKey(crate, p);
        }
    }

    private void distributeCrateKey(Crate crate, Player p) {
        if (optionManager.<Boolean>valueOf(Option.LOOTCRATE_CLAIM_ENABLED)) {
            if (optionManager.<Boolean>valueOf(Option.PRIORITIZE_INVENTORY_OVER_CLAIM))
                p.getInventory().addItem(ObjUtils.assignCrateToKey(plugin, crate));
            else
                keyCacheManager.update(p.getUniqueId(), crate);
        } else {
            if (InventoryUtils.isFull(p.getInventory())) {
                // Previously silently dropped the key with no feedback to anyone.
                messageManager.sendMessage(p, Message.LOOTCRATE_COMMAND_CLAIM_FULL_INVENTORY,
                        ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName(), Placeholder.PLAYER_NAME, p.getName()));
            } else {
                p.getInventory().addItem(ObjUtils.assignCrateToKey(plugin, crate));
            }
        }
    }

    private void sendGiveMessage(Player p, Crate crate, int amount) {
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_GIVE_SUCCESS_SENDER,
                ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName(),
                        Placeholder.PLAYER_NAME, p == null ? "everyone" : p.getName(), Placeholder.KEY_AMOUNT, amount + ""));

        if (p == null) {
            for (Player pl : Bukkit.getOnlinePlayers()) {
                messageManager.sendMessage(pl, Message.LOOTCRATE_COMMAND_GIVE_SUCCESS_RECEIVER,
                        ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName(),
                                Placeholder.SENDER_NAME, sender.getName(), Placeholder.KEY_AMOUNT, amount + ""));
            }
        } else
            messageManager.sendMessage(p, Message.LOOTCRATE_COMMAND_GIVE_SUCCESS_RECEIVER,
                    ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "", Placeholder.CRATE_NAME, crate.getName(),
                            Placeholder.SENDER_NAME, sender.getName(), Placeholder.KEY_AMOUNT, amount + ""));
    }

    // gui

    private void runGui() {
        if (testPlayer())
            return;

        Player p = (Player) sender;

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_GUI, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        DynamicFrame frame = new CrateMainMenuFrame(plugin, p);
        if (args.length == 2) {
            Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
            if (crate == null) {
                messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                        ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
                return;
            }
            frame = new CrateFrame(plugin, p, crate);
        }

        inventoryManager.openFrame(p, frame);
    }

    private List<String> tabGui() {
        List<String> list = new LinkedList<String>();

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesNamesToList(list, cacheManager);
        }

        return list;
    }

    // items

    private void runItems() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_ITEMS, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length != 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ITEMS_USAGE, null);
            return;
        }
        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ITEMS_USAGE, null);
            return;
        }
        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        List<CrateItem> items = crate.getItems();
        for (CrateItem item : items) {
            Map<Placeholder, String> map = new HashMap<Placeholder, String>();
            map.put(Placeholder.ITEM_ID, item.getId() + "");
            map.put(Placeholder.ITEM_TYPE, item.getItem().getType() + "");
            map.put(Placeholder.ITEM_MIN_AMOUNT, item.getMinAmount() + "");
            map.put(Placeholder.ITEM_MAX_AMOUNT, item.getMaxAmount() + "");
            map.put(Placeholder.ITEM_CHANCE, item.getChance() + "");
            map.put(Placeholder.ITEM_NAME, ItemUtils.getOrCreateItemMeta(item.getItem()).getDisplayName().length() == 0 ? "None"
                    : ItemUtils.getOrCreateItemMeta(item.getItem()).getDisplayName());
            map.put(Placeholder.ITEM_COMMANDS, item.getCommands().size() + "");
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_ITEMS_FORMAT, ImmutableMap.copyOf(map));
        }
    }

    private List<String> tabItems() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_ITEMS, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        return list;
    }

    // key

    private void runKey() {
        if (testPlayer())
            return;

        Player p = (Player) sender;

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_KEY, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_KEY_USAGE, null);
            return;
        }
        if (p.getInventory().getItemInMainHand().getType() == Material.AIR) {
            messageManager.sendMessage(sender, Message.MUST_HOLD_ITEM, null);
            return;
        }
        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_KEY_USAGE, null);
            return;
        }
        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }

        CrateKey key = new CrateKey(p.getInventory().getItemInMainHand(), Boolean.parseBoolean(args[2]));
        crate.setKey(key);
        cacheManager.update(crate);
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_KEY_SUCCESS, ImmutableMap
                .of(Placeholder.CRATE_NAME, "" + crate.getName(), Placeholder.CRATE_ID, "" + crate.getId()));
        p.getInventory().setItemInMainHand(ObjUtils.assignCrateToKey(plugin, crate));
    }

    private List<String> tabKey() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_KEY, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 3) {
            list.add("[Is Glowing]");
            list.add("true");
            list.add("false");
        }
        return list;
    }

    // list

    private void runList() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_LIST, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length != 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_LIST_USAGE, null);
            return;
        }

        List<Crate> crates = cacheManager.getCache();
        for (Crate crate : crates) {
            Map<Placeholder, String> map = new HashMap<Placeholder, String>();
            map.put(Placeholder.CRATE_ID, crate.getId() + "");
            map.put(Placeholder.CRATE_NAME, crate.getName());
            map.put(Placeholder.CRATE_ITEM_COUNT, crate.getItems().size() + "");
            map.put(Placeholder.CRATE_KEY_TYPE,
                    crate.getKey().getItem() == null ? "None" : crate.getKey().getItem().getType() + "");
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_LIST_FORMAT, ImmutableMap.copyOf(map));
        }
    }

    private List<String> tabList() {
        return new LinkedList<String>();
    }

    // option

    private void runOption() {
        if (testPlayer())
            return;

        Player p = (Player) sender;

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_GUI, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length < 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_OPTION_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        inventoryManager.openFrame(p, new CrateOptionMainMenuFrame(plugin, p, crate));
    }

    private List<String> tabOption() {
        List<String> list = new LinkedList<String>();

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesNamesToList(list, cacheManager);
        }

        return list;
    }

    // preview

    private void runPreview() {
        if (testPlayer())
            return;
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_PREVIEW, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_PREVIEW_USAGE, null);
            return;
        }

        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_PREVIEW_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }

        CrateViewFrame frame = new CrateViewFrame(plugin, (Player) sender, crate);
        frame.open();

        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_PREVIEW_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_NAME, crate.getName(), Placeholder.CRATE_ID, "" + crate.getId()));
    }

    private List<String> tabPreview() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_PREVIEW, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesNamesToList(list, cacheManager);
        }

        if (args.length == 3)
            args[2] = "";
        return list;
    }

    // reload

    private void runReload() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_RELOAD, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        plugin.reloadConfig();
        plugin.reload();

        if (plugin.getHoloManager() != null) {
            plugin.getHoloManager().reload();
        }

        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_RELOAD_SUCCESS, null);
    }

    private List<String> tabReload() {
        return null;
    }

    // remove

    private void runRemove() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_REMOVE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length <= 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_REMOVE_USAGE, null);
            return;
        }
        if (CommandUtils.tryParse(args[1]) == null || CommandUtils.tryParse(args[2]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_REMOVE_USAGE, null);
            return;
        }
        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        CrateItem item = crate.getItem(CommandUtils.tryParse(args[2]));
        if (item == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_ITEM_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1]), Placeholder.ITEM_ID,
                            "" + CommandUtils.tryParse(args[2])));
            return;
        }
        crate.removeItem(item);
        cacheManager.update(crate);
        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_REMOVE_SUCCESS,
                ImmutableMap.of(Placeholder.CRATE_ID, "" + crate.getId(), Placeholder.CRATE_NAME, crate.getName(),
                        Placeholder.ITEM_ID, "" + CommandUtils.tryParse(args[2])));
    }

    private List<String> tabRemove() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_REMOVE, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            TabUtils.addCratesToList(list, cacheManager);
        }
        if (args.length == 3) {
            list.add("[ItemID]");
            TabUtils.addCrateItemsToListFromID(list, cacheManager, Integer.parseInt(args[1]));
        }
        return list;
    }

    // set

    private void runSet() {
        if (testPlayer())
            return;

        Player p = (Player) sender;

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_SET, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length < 2) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }

        Block targetBlock = p.getTargetBlockExact(10);
        if (targetBlock == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }
        Location l = targetBlock.getLocation();
        ImmutableMap<Placeholder, String> map1 = ImmutableMap.of(Placeholder.X, l.getBlockX() + "", Placeholder.Y,
                l.getBlockY() + "", Placeholder.Z, l.getBlockZ() + "");
        if (args[1].equalsIgnoreCase("none")) {
            if (plugin.isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
                plugin.getHoloManager().removeHologramAt(l);
            cacheManager.removeCrateLocation(l);

            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_REMOVE_SUCCESS, map1);
            return;
        }

        if (CommandUtils.tryParse(args[1]) == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }

        Crate crate = cacheManager.getCrateById(CommandUtils.tryParse(args[1]));
        if (crate == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_NOT_FOUND,
                    ImmutableMap.of(Placeholder.CRATE_ID, "" + CommandUtils.tryParse(args[1])));
            return;
        }
        ImmutableMap<Placeholder, String> map = ImmutableMap.of(Placeholder.CRATE_ID, crate.getId() + "",
                Placeholder.CRATE_NAME, crate.getName(), Placeholder.X, l.getBlockX() + "", Placeholder.Y,
                l.getBlockY() + "", Placeholder.Z, l.getBlockZ() + "");

        if (cacheManager.getLocationList().containsKey(l)) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_FAILURE, map);
            return;
        }
        cacheManager.addCrateLocation(l, crate);

        // create hologram
        if (plugin.isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
            plugin.getHoloManager().createHologram(l.getBlock(), crate);

        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_SUCCESS, map);
    }

    private List<String> tabSet() {
        List<String> list = new LinkedList<String>();

        if (!hasAny(Permission.COMMAND_LOOTCRATE_SET, Permission.COMMAND_LOOTCRATE_ADMIN))
            return list;

        if (args.length == 2) {
            list.add("[CrateID]");
            list.add("none");
            TabUtils.addCratesNamesToList(list, cacheManager);
        }
        return list;
    }

    // unset

    private void runUnset() {
        if (testPlayer())
            return;

        Player p = (Player) sender;

        if (!testPermissions(Permission.COMMAND_LOOTCRATE_SET, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length < 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }

        Block targetBlock = p.getTargetBlockExact(10);
        if (targetBlock == null) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_USAGE, null);
            return;
        }
        Location l = targetBlock.getLocation();

        ImmutableMap<Placeholder, String> map = ImmutableMap.of(Placeholder.X, l.getBlockX() + "", Placeholder.Y,
                l.getBlockY() + "", Placeholder.Z, l.getBlockZ() + "");

        if (!cacheManager.getLocationList().containsKey(l)) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_FAILURE, map);
            return;
        }
        if (plugin.isHologramPluginDetected(HologramPlugin.DECENT_HOLOGRAMS))
            plugin.getHoloManager().removeHologramAt(l);
        cacheManager.removeCrateLocation(l);

        messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_SET_SUCCESS, map);
    }

    private List<String> tabUnset() {
        return new LinkedList<String>();
    }

    // version

    private void runVersion() {
        if (!testPermissions(Permission.COMMAND_LOOTCRATE_VERSION, Permission.COMMAND_LOOTCRATE_ADMIN))
            return;

        if (args.length != 1) {
            messageManager.sendMessage(sender, Message.LOOTCRATE_COMMAND_VERION_USAGE, null);
            return;
        }

        plugin.getManager(UpdateManager.class).sendNotificationCommandSender(sender);
    }

    private List<String> tabVersion() {
        return null;
    }

}
