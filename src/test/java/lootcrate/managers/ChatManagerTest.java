package lootcrate.managers;

import lootcrate.enums.ChatState;
import lootcrate.objects.ChatSession;
import lootcrate.objects.Crate;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * ChatState used to be an enum with mutable crate/crateItem fields - since enum constants
 * are JVM-wide singletons, two players in the same wizard step (e.g. both renaming a crate)
 * shared and overwrote the same crate reference. These tests exercise the fix: crate/item
 * context now lives per-player in a ChatSession, not on the shared ChatState constant.
 * ChatManager itself needs no server (no Bukkit calls outside sendNotification/messages),
 * so a null LootCrate/MessageManager is fine as long as sendNotification isn't called.
 */
public class ChatManagerTest {

    @Test
    public void chatStateHasNoMutableFields() {
        // Regression guard for the root cause: ChatState must stay a plain enum with no
        // crate/item state of its own, or the shared-singleton bug can silently return.
        assertTrue(ChatState.class.getDeclaredFields().length == 0
                || java.util.Arrays.stream(ChatState.class.getDeclaredFields()).allMatch(f -> f.isEnumConstant() || f.isSynthetic()));
    }

    @Test
    public void twoPlayersInTheSameStateKeepIndependentCrates() {
        ChatManager manager = new ChatManager(null, null);
        Crate crateA = new Crate("A");
        crateA.setId(1);
        Crate crateB = new Crate("B");
        crateB.setId(2);

        org.bukkit.entity.Player playerA = mockPlayer();
        org.bukkit.entity.Player playerB = mockPlayer();

        manager.addPlayer(playerA, new ChatSession(ChatState.CHANGE_CRATE_NAME, crateA));
        manager.addPlayer(playerB, new ChatSession(ChatState.CHANGE_CRATE_NAME, crateB));

        assertSame(crateA, manager.getSession(playerA).getCrate());
        assertSame(crateB, manager.getSession(playerB).getCrate());
    }

    @Test
    public void removePlayerClearsOnlyThatPlayersSession() {
        ChatManager manager = new ChatManager(null, null);
        Crate crate = new Crate("Test");
        org.bukkit.entity.Player playerA = mockPlayer();
        org.bukkit.entity.Player playerB = mockPlayer();

        manager.addPlayer(playerA, new ChatSession(ChatState.CREATE_CRATE_NAME, crate));
        manager.addPlayer(playerB, new ChatSession(ChatState.CREATE_CRATE_NAME, crate));

        manager.removePlayer(playerA);

        assertFalse(manager.hasState(playerA));
        assertTrue(manager.hasState(playerB));
    }

    @Test
    public void forgetPlayerRemovesSessionByUuid() {
        ChatManager manager = new ChatManager(null, null);
        org.bukkit.entity.Player player = mockPlayer();
        manager.addPlayer(player, new ChatSession(ChatState.CREATE_CRATE_NAME, null));

        manager.forgetPlayer(player.getUniqueId());

        assertFalse(manager.hasState(player));
        assertNull(manager.getSession(player));
    }

    /** Minimal Player stub: only getUniqueId() is used by ChatManager. */
    private org.bukkit.entity.Player mockPlayer() {
        java.util.UUID uuid = java.util.UUID.randomUUID();
        return (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[]{org.bukkit.entity.Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getUniqueId")) return uuid;
                    if (method.getName().equals("hashCode")) return uuid.hashCode();
                    if (method.getName().equals("equals")) return proxy == args[0];
                    return null;
                });
    }
}
