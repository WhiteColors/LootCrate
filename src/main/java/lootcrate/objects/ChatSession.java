package lootcrate.objects;

import lootcrate.enums.ChatState;

/**
 * Per-player chat-input wizard context: which step (ChatState) the player is in, and which
 * crate/item that step is editing. Replaces storing crate/item directly on the ChatState
 * enum constant, which was a JVM-wide singleton shared by every player.
 */
public class ChatSession {
    private final ChatState state;
    private final Crate crate;
    private CrateItem crateItem;

    public ChatSession(ChatState state, Crate crate) {
        this.state = state;
        this.crate = crate;
    }

    public ChatSession(ChatState state, Crate crate, CrateItem crateItem) {
        this.state = state;
        this.crate = crate;
        this.crateItem = crateItem;
    }

    public ChatState getState() {
        return state;
    }

    public Crate getCrate() {
        return crate;
    }

    public CrateItem getCrateItem() {
        return crateItem;
    }
}
