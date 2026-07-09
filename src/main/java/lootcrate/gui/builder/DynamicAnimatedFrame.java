package lootcrate.gui.builder;

import lootcrate.LootCrate;
import org.bukkit.entity.Player;

/**
 * A DynamicFrame that plays an animation (e.g. crate opening) via showAnimation().
 */
public abstract class DynamicAnimatedFrame extends DynamicFrame {

    public DynamicAnimatedFrame(LootCrate plugin, Player p, String title) {
        super(plugin, p, title, 45);
    }

    public abstract void showAnimation();

}
