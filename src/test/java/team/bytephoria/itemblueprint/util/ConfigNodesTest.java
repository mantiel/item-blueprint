package team.bytephoria.itemblueprint.util;

import org.bukkit.Color;
import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.TestSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigNodesTest {

    @Test
    void parsesValidHexColors() {
        assertEquals(Color.fromRGB(0x00FF00), ConfigNodes.parseHexColor("#00FF00"));
        assertEquals(Color.fromRGB(0x00FF00), ConfigNodes.parseHexColor("00ff00"));
        assertEquals(Color.fromRGB(0xABCDEF), ConfigNodes.parseHexColor(" #aBcDeF "));
        assertNotNull(ConfigNodes.parseHexColor("#000000"));
    }

    @Test
    void rejectsInvalidHexColors() {
        assertNull(ConfigNodes.parseHexColor(""));
        assertNull(ConfigNodes.parseHexColor("#12345"));
        assertNull(ConfigNodes.parseHexColor("#1234567"));
        assertNull(ConfigNodes.parseHexColor("#GGGGGG"));
        assertNull(ConfigNodes.parseHexColor("#-12345"));
        assertNull(ConfigNodes.parseHexColor("#+12345"));
        assertNull(ConfigNodes.parseHexColor("red"));
        assertNull(ConfigNodes.parseHexColor("##123456"));
    }

    @Test
    void requiredStringReportsMissingBlankAndWrongShape() {
        final ConfigurationNode node = TestSupport.yaml("""
                present: value
                blank: "  "
                scalar: 42
                list:
                  - a
                """);

        assertEquals("value", ConfigNodes.requiredString(node, "present").orElseThrow());

        final BlueprintResponse<String> missing = ConfigNodes.requiredString(node, "missing");
        assertFalse(missing.isSuccess());
        assertEquals(BlueprintResult.MISSING_FIELD, missing.result());
        assertEquals("missing", missing.path());

        final BlueprintResponse<String> blank = ConfigNodes.requiredString(node, "blank");
        assertFalse(blank.isSuccess());
        assertEquals(BlueprintResult.MISSING_FIELD, blank.result());

        final BlueprintResponse<String> list = ConfigNodes.requiredString(node, "list");
        assertFalse(list.isSuccess());
        assertEquals(BlueprintResult.INVALID_VALUE, list.result());
        assertEquals("list", list.path());

        assertEquals("42", ConfigNodes.requiredString(node, "scalar").orElseThrow());
    }

    @Test
    void intFieldUsesFallbackOnlyWhenAbsent() {
        final ConfigurationNode node = TestSupport.yaml("""
                number: 7
                quoted: "12"
                decimal: 1.5
                word: abc
                empty:
                nested:
                  value: 1
                """);

        assertEquals(3, ConfigNodes.intField(node, "missing", 3).orElseThrow());
        assertEquals(3, ConfigNodes.intField(node, "empty", 3).orElseThrow());
        assertEquals(7, ConfigNodes.intField(node, "number", 3).orElseThrow());
        assertEquals(12, ConfigNodes.intField(node, "quoted", 3).orElseThrow());

        final BlueprintResponse<Integer> decimal = ConfigNodes.intField(node, "decimal", 3);
        assertFalse(decimal.isSuccess());
        assertEquals(BlueprintResult.INVALID_VALUE, decimal.result());
        assertEquals("decimal", decimal.path());

        final BlueprintResponse<Integer> word = ConfigNodes.intField(node, "word", 3);
        assertFalse(word.isSuccess());
        assertEquals(BlueprintResult.INVALID_VALUE, word.result());

        final BlueprintResponse<Integer> nested = ConfigNodes.intField(node, "nested", 3);
        assertFalse(nested.isSuccess());
        assertEquals(BlueprintResult.INVALID_VALUE, nested.result());
        assertEquals("nested", nested.path());
    }

    @Test
    void booleanFieldUsesFallbackOnlyWhenAbsent() {
        final ConfigurationNode node = TestSupport.yaml("""
                enabled: true
                disabled: false
                text: "true"
                invalid: maybe
                """);

        assertTrue(ConfigNodes.booleanField(node, "missing", true).orElseThrow());
        assertTrue(ConfigNodes.booleanField(node, "enabled", false).orElseThrow());
        assertFalse(ConfigNodes.booleanField(node, "disabled", true).orElseThrow());
        assertTrue(ConfigNodes.booleanField(node, "text", false).orElseThrow());
        assertFalse(ConfigNodes.booleanField(node, "invalid", true).isSuccess());
    }

    @Test
    void doubleFieldValidatesNumber() {
        final ConfigurationNode node = TestSupport.yaml("""
                amount: 2.5
                integer: 4
                word: fast
                """);

        assertEquals(2.5, ConfigNodes.doubleField(node, "amount", 0.0).orElseThrow());
        assertEquals(4.0, ConfigNodes.doubleField(node, "integer", 0.0).orElseThrow());
        assertEquals(0.0, ConfigNodes.doubleField(node, "missing", 0.0).orElseThrow());
        assertFalse(ConfigNodes.doubleField(node, "word", 0.0).isSuccess());
    }

    @Test
    void kebabToEnumHandlesNullsAndUnknownValues() {
        assertEquals(SampleEnum.SOME_VALUE, ConfigNodes.kebabToEnum("some-value", SampleEnum.class));
        assertEquals(SampleEnum.SOME_VALUE, ConfigNodes.kebabToEnum(" SOME_VALUE ", SampleEnum.class));
        assertNull(ConfigNodes.kebabToEnum(null, SampleEnum.class));
        assertNull(ConfigNodes.kebabToEnum("", SampleEnum.class));
        assertNull(ConfigNodes.kebabToEnum("unknown", SampleEnum.class));
    }

    private enum SampleEnum {
        SOME_VALUE
    }

}
