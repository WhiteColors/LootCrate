package lootcrate.managers;

import lootcrate.LootCrate;
import lootcrate.commands.CrateCommandController;
import lootcrate.commands.MessageCommand;
import lootcrate.commands.MetaCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public class CommandManager extends BasicManager implements CommandExecutor, TabCompleter {
    private final MessageManager messageManager;
    private final CrateManager crateManager;
    private final CrateRepository crateRepository;
    private CrateCommandController lootcrateController;
    private MessageCommand messageCommand;
    private MetaCommand metaCommand;

    public CommandManager(LootCrate plugin, MessageManager messageManager, CrateManager crateManager, CrateRepository crateRepository) {
        super(plugin);
        this.messageManager = messageManager;
        this.crateManager = crateManager;
        this.crateRepository = crateRepository;
    }

    /**
     * Created lazily on first use so all managers are guaranteed to be enabled,
     * then reused for every execution and tab-complete keystroke.
     */
    private CrateCommandController lootcrateController() {
        if (lootcrateController == null)
            lootcrateController = new CrateCommandController(this.getPlugin());
        return lootcrateController;
    }

    private MessageCommand messageCommand() {
        if (messageCommand == null)
            messageCommand = new MessageCommand(this.getPlugin());
        return messageCommand;
    }

    private MetaCommand metaCommand() {
        if (metaCommand == null)
            metaCommand = new MetaCommand(this.getPlugin());
        return metaCommand;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (cmd.getName().equalsIgnoreCase("message"))
            messageCommand().execute(sender, args);
        if (cmd.getName().equalsIgnoreCase("lootcrate"))
            lootcrateController().execute(sender, args);
        if (cmd.getName().equalsIgnoreCase("meta"))
            metaCommand().execute(sender, args);
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (cmd.getName().equalsIgnoreCase("message"))
            return messageCommand().tabComplete(sender, args);
        if (cmd.getName().equalsIgnoreCase("lootcrate"))
            return lootcrateController().tabComplete(sender, args);
        if (cmd.getName().equalsIgnoreCase("meta"))
            return metaCommand().tabComplete(sender, args);
        return null;
    }

    @Override
    public void enable() {
        this.getPlugin().getCommand("message").setExecutor(this);
        this.getPlugin().getCommand("message").setTabCompleter(this);
        this.getPlugin().getCommand("lootcrate").setExecutor(this);
        this.getPlugin().getCommand("lootcrate").setTabCompleter(this);
        this.getPlugin().getCommand("meta").setExecutor(this);
        this.getPlugin().getCommand("meta").setTabCompleter(this);
    }

    @Override
    public void disable() {

    }
}