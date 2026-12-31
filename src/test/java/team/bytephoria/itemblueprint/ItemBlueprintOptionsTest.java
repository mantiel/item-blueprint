package team.bytephoria.itemblueprint;

import org.junit.jupiter.api.Test;
import team.bytephoria.itemblueprint.text.TextSerializers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemBlueprintOptionsTest {

    @Test
    void defaultsAreSensible() {
        final ItemBlueprintOptions options = ItemBlueprintOptions.defaults();

        assertEquals("item-blueprint", options.namespace());
        assertSame(TextSerializers.miniMessage(), options.textSerializer());
        assertTrue(options.strictComponents());
    }

    @Test
    void builderOverridesValues() {
        final ItemBlueprintOptions options = ItemBlueprintOptions.builder()
                .namespace("my-plugin")
                .textSerializer(TextSerializers.plain())
                .lenientComponents()
                .build();

        assertEquals("my-plugin", options.namespace());
        assertSame(TextSerializers.plain(), options.textSerializer());
        assertFalse(options.strictComponents());
    }

    @Test
    void rejectsInvalidNamespaces() {
        assertThrows(IllegalArgumentException.class, () -> ItemBlueprintOptions.builder().namespace("MyPlugin"));
        assertThrows(IllegalArgumentException.class, () -> ItemBlueprintOptions.builder().namespace("has space"));
        assertThrows(IllegalArgumentException.class, () -> ItemBlueprintOptions.builder().namespace(""));
        assertThrows(NullPointerException.class, () -> ItemBlueprintOptions.builder().namespace(null));
    }

}
