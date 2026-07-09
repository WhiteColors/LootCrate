package lootcrate.objects;

import org.junit.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CooldownTest {

    @Test
    public void isOverWhenCooldownExpired() {
        long tenSecondsAgo = System.currentTimeMillis() - 10_000;
        Cooldown cooldown = new Cooldown(UUID.randomUUID(), 123, tenSecondsAgo, 5);
        assertTrue(cooldown.isOver());
        assertEquals(0D, cooldown.getTimeLeft(), 0.0001);
    }

    @Test
    public void isNotOverWhileCooldownRunning() {
        Cooldown cooldown = new Cooldown(UUID.randomUUID(), 123, System.currentTimeMillis(), 60);
        assertFalse(cooldown.isOver());
        assertTrue(cooldown.getTimeLeft() > 0);
        assertTrue(cooldown.getTimeLeft() <= 60);
    }

    @Test
    public void serializeRoundTripsThroughMapConstructor() {
        UUID uuid = UUID.randomUUID();
        Cooldown original = new Cooldown(uuid, 42, 1_000_000L, 30);

        Map<String, Object> data = original.serialize();
        Cooldown copy = new Cooldown(data);

        assertEquals(uuid, copy.getUuid());
        assertEquals(42, copy.getCrateId());
        assertEquals(1_000_000L, copy.getLastOpenTimeMils());
        assertEquals(30, copy.getCooldownTime());
    }
}
