package team.bytephoria.itemblueprint.context;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintContextTest {

    @Test
    void emptyContextLeavesTextUntouched() {
        assertEquals("Hello {player}", BlueprintContext.empty().resolve("Hello {player}"));
    }

    @Test
    void resolvesKnownPlaceholdersAndKeepsUnknownOnes() {
        final BlueprintContext context = BlueprintContext.builder()
                .placeholder("player", "Steve")
                .placeholder("price", "100")
                .build();

        assertEquals("Hello Steve, price 100, {missing}", context.resolve("Hello {player}, price {price}, {missing}"));
    }

    @Test
    void placeholderValuesAreNotReResolved() {
        final BlueprintContext context = BlueprintContext.builder()
                .placeholder("a", "{b}")
                .placeholder("b", "value")
                .build();

        assertEquals("{b}", context.resolve("{a}"));
    }

    @Test
    void placeholderValuesWithSpecialRegexCharactersAreSafe() {
        final BlueprintContext context = BlueprintContext.builder()
                .placeholder("name", "$1\\spooky")
                .build();

        assertEquals("$1\\spooky", context.resolve("{name}"));
    }

    @Test
    void onlyLowercasePlaceholderNamesAreReplaced() {
        final BlueprintContext context = BlueprintContext.builder()
                .placeholder("Player", "Steve")
                .build();

        assertEquals("{Player}", context.resolve("{Player}"));
    }

    @Test
    void builderIsNotAffectedByLaterMutationsOfInputMap() {
        final Map<String, String> values = new HashMap<>();
        values.put("player", "Steve");
        final BlueprintContext context = BlueprintContext.builder().placeholders(values).build();
        values.put("player", "Alex");

        assertEquals("Steve", context.resolve("{player}"));
    }

    @Test
    void builderRejectsNulls() {
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholder(null, "x"));
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholder("x", null));
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholders((Map<String, String>) null));
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholders((List<String>) null));
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholders((String[]) null));
    }

    @Test
    void hasPlaceholdersDetectsValidTokens() {
        assertTrue(BlueprintContext.hasPlaceholders("{player}"));
        assertTrue(BlueprintContext.hasPlaceholders("hello {player_name-2}!"));
        assertFalse(BlueprintContext.hasPlaceholders("plain text"));
        assertFalse(BlueprintContext.hasPlaceholders(""));
        assertFalse(BlueprintContext.hasPlaceholders("asdasd{aa"));
        assertFalse(BlueprintContext.hasPlaceholders("{"));
        assertFalse(BlueprintContext.hasPlaceholders("{}"));
        assertFalse(BlueprintContext.hasPlaceholders("{Player}"));
        assertFalse(BlueprintContext.hasPlaceholders("{player name}"));
    }

    @Test
    void staticFactoriesAndConvenienceOverloadsWork() {
        assertEquals("Steve", BlueprintContext.of("player", "Steve").resolve("{player}"));
        final BlueprintContext integerContext = BlueprintContext.builder()
                .placeholder("price", 100)
                .build();
        assertEquals("100", integerContext.resolve("{price}"));

        final BlueprintContext pairs = BlueprintContext.of("a", "1", "b", "2", "trailing");
        assertEquals("1-2-trailing", pairs.resolve("{a}-{b}-trailing"));

        final BlueprintContext list = BlueprintContext.builder()
                .placeholders(List.of("a", "1", "b", "2"))
                .build();
        assertEquals("1/2", list.resolve("{a}/{b}"));

        final BlueprintContext map = BlueprintContext.of(Map.of("player", "Alex"));
        assertEquals("Alex", map.resolve("{player}"));
    }

    @Test
    void leavesMalformedAndNestedBracesConsistent() {
        final BlueprintContext context = BlueprintContext.of("player", "Steve");

        assertEquals("prefix {unclosed", context.resolve("prefix {unclosed"));
        assertEquals("{Steve", context.resolve("{{player}"));
        assertEquals("{missing}", context.resolve("{missing}"));
        assertEquals("Steve-Steve", context.resolve("{player}-{player}"));

        final BlueprintContext bracesInValue = BlueprintContext.of("a", "{b}");
        assertEquals("{b}-{b}", bracesInValue.resolve("{a}-{a}"));
    }

    @Test
    void returnsSameStringWhenNothingIsReplaced() {
        final BlueprintContext context = BlueprintContext.of("player", "Steve");
        final String raw = "Hello {missing}, {Player}, {bad.key}";

        assertSame(raw, context.resolve(raw));
    }

    @Test
    void ignoresKeysOutsideLowercasePlaceholderAlphabet() {
        final BlueprintContext context = BlueprintContext.builder()
                .placeholder("Player", "Steve")
                .placeholder("bad.key", "nope")
                .build();

        assertEquals("{Player} {bad.key}", context.resolve("{Player} {bad.key}"));
    }

}
