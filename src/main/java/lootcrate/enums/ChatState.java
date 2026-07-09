package lootcrate.enums;

/**
 * Pure type tag for which chat-input wizard step a player is in. Deliberately has NO
 * mutable fields: enum constants are JVM-wide singletons, so a `crate`/`crateItem` field
 * here would be shared by every player using this state at once (e.g. two admins renaming
 * different crates simultaneously would silently overwrite each other's target crate).
 * The per-player crate/item context now lives in ChatManager's ChatSession, not here.
 */
public enum ChatState {
    CHANGE_CRATE_NAME,
    CHANGE_CRATE_MESSAGE,
    CHANGE_CRATE_SOUND,
    CREATE_CRATE_NAME,
    ADD_ITEM_COMMAND,
    CHANGE_CRATE_KNOCKBACK,
    CHANGE_CRATE_COOLDOWN,
    NONE
}
