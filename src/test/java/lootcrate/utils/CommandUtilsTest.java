package lootcrate.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CommandUtilsTest {

    @Test
    public void builderJoinsArgsFromStartingIndex() {
        assertEquals("b c", CommandUtils.builder(new String[]{"a", "b", "c"}, 1));
        assertEquals("a b c", CommandUtils.builder(new String[]{"a", "b", "c"}, 0));
        assertEquals("c", CommandUtils.builder(new String[]{"a", "b", "c"}, 2));
    }

    @Test
    public void builderReturnsEmptyWhenIndexBeyondArgs() {
        assertEquals("", CommandUtils.builder(new String[]{"a"}, 5));
        assertEquals("", CommandUtils.builder(new String[]{}, 1));
    }

    @Test
    public void builderTranslatesColorCodes() {
        assertEquals("§aHello", CommandUtils.builder(new String[]{"&aHello"}, 0));
    }

    @Test
    public void tryParseReturnsValueOrNull() {
        assertEquals(Integer.valueOf(42), CommandUtils.tryParse("42"));
        assertEquals(Integer.valueOf(-7), CommandUtils.tryParse("-7"));
        assertNull(CommandUtils.tryParse("abc"));
        assertNull(CommandUtils.tryParse(""));
        assertNull(CommandUtils.tryParse("4.2"));
    }

    @Test
    public void tryParseLongFallsBackToZero() {
        assertEquals(Long.valueOf(123456789L), CommandUtils.tryParseLong("123456789"));
        assertEquals(Long.valueOf(0L), CommandUtils.tryParseLong("not a number"));
    }

    @Test
    public void tryParseDoubleReturnsValueOrNull() {
        // tryParseDouble used to silently fall back to 0.0 on invalid input, so a typo'd
        // chance in "/lootcrate add" became a real (and wrong) 0% chance with no error
        // message - it now returns null like tryParse(), so callers can detect and reject it.
        assertEquals(2.5, CommandUtils.tryParseDouble("2.5"), 0.0001);
        assertNull(CommandUtils.tryParseDouble("oops"));
        assertNull(CommandUtils.tryParseDouble(""));
    }
}
