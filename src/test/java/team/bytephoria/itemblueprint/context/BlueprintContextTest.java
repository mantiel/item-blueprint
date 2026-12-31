package team.bytephoria.itemblueprint.context;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertThrows(NullPointerException.class, () -> BlueprintContext.builder().placeholders(null));
    }

    @Test
    void hasPlaceholdersDetectsOpeningBrace() {
        assertTrue(BlueprintContext.hasPlaceholders("{player}"));
        assertFalse(BlueprintContext.hasPlaceholders("plain text"));
        assertFalse(BlueprintContext.hasPlaceholders(""));
    }

}
