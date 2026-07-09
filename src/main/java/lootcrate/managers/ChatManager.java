package lootcrate.managers;

import com.google.common.collect.ImmutableMap;
import lootcrate.LootCrate;
import lootcrate.enums.CrateOptionType;
import lootcrate.enums.Message;
import lootcrate.enums.Placeholder;
import lootcrate.objects.ChatSession;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ChatManager extends BasicManager {
    /**
     * Keyed by UUID rather than the Player object itself: a Player instance pins the whole
     * entity (and everything it references) in memory. forgetPlayer() (called from
     * GuiClickDispatcher.onPlayerQuit) purges the entry on quit so an abandoned wizard
     * doesn't linger forever.
     */
    private final Map<UUID, ChatSession> map;
    private final MessageManager messageManager;

    /**
     * Constructor of ChatManager
     *
     * @param plugin Instance of plugin
     */
    public ChatManager(LootCrate plugin, MessageManager messageManager) {
        super(plugin);
        this.messageManager = messageManager;
        map = new HashMap<UUID, ChatSession>();
    }

    public void addPlayer(Player p, ChatSession session) {
        map.put(p.getUniqueId(), session);
    }

    public void removePlayer(Player p) {
        map.remove(p.getUniqueId());
    }

    /** Called on player quit so an abandoned chat wizard doesn't linger forever. */
    public void forgetPlayer(UUID uuid) {
        map.remove(uuid);
    }

    public ChatSession getSession(Player p) {
        return map.get(p.getUniqueId());
    }

    public boolean hasState(Player p) {
        return map.containsKey(p.getUniqueId());
    }

    public void sendNotification(Player p) {
        ChatSession session = getSession(p);
        if (session == null)
            return;

        switch (session.getState()) {
            case CHANGE_CRATE_NAME:
                messageManager.sendMessage(p, Message.LOOTCRATE_CHANGE_CRATE_NAME, null);
                break;
            case CHANGE_CRATE_MESSAGE:
                messageManager.sendMessage(p, Message.LOOTCRATE_CHANGE_CRATE_MESSAGE, null);
                break;
            case CHANGE_CRATE_SOUND:
                messageManager.sendMessage(p, Message.LOOTCRATE_CHANGE_CRATE_SOUND, null);
                break;
            case CREATE_CRATE_NAME:
                messageManager.sendMessage(p, Message.LOOTCRATE_CREATE_CRATE_NAME, null);
                break;
            case ADD_ITEM_COMMAND:
                messageManager.sendMessage(p, Message.LOOTCRATE_ADD_ITEM_COMMAND, null);
                break;
            case CHANGE_CRATE_KNOCKBACK:
                messageManager.sendMessage(p, Message.LOOTCRATE_CHANGE_CRATE_KNOCKBACK, ImmutableMap.of(Placeholder.KNOCKBACK, session.getCrate().getOption(CrateOptionType.KNOCK_BACK).getValue().toString()));
                break;
            case CHANGE_CRATE_COOLDOWN:
                messageManager.sendMessage(p, Message.LOOTCRATE_CHANGE_CRATE_COOLDOWN, ImmutableMap.of(Placeholder.COOLDOWN, session.getCrate().getOption(CrateOptionType.COOLDOWN).getValue().toString()));
                break;
            default:
                break;

        }
    }

    @Override
    public void enable() {
    }

    @Override
    public void disable() {

    }
}
