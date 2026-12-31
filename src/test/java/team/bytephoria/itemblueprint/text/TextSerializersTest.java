package team.bytephoria.itemblueprint.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import team.bytephoria.itemblueprint.text.builtin.LegacyAmpersandTextSerializer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextSerializersTest {

    @Test
    void plainSerializerKeepsRawMarkup() {
        assertEquals("<red>Hello", PlainTextComponentSerializer.plainText().serialize(TextSerializers.plain().serialize("<red>Hello")));
    }

    @Test
    void miniMessageSerializerInterpretsTags() {
        final var component = TextSerializers.miniMessage().serialize("<red>Hello <bold>World");
        assertEquals("Hello World", PlainTextComponentSerializer.plainText().serialize(component));
    }

    @Test
    void legacySerializerHandlesAmpersandCodes() {
        final var component = TextSerializers.legacyAmpersand().serialize("&aHello &lWorld");
        assertEquals("Hello World", PlainTextComponentSerializer.plainText().serialize(component));
        assertEquals(TextColor.color(0x55FF55), component.color());
        final Component boldChild = component.children().get(0);
        assertEquals("World", PlainTextComponentSerializer.plainText().serialize(boldChild));
        assertEquals(TextDecoration.State.TRUE, boldChild.decoration(TextDecoration.BOLD));
    }

    @Test
    void legacyHexColorsAreOptIn() {
        final var withoutHex = TextSerializers.legacyAmpersand().serialize("&#ff0000Red");
        assertEquals("&#ff0000Red", PlainTextComponentSerializer.plainText().serialize(withoutHex));
        assertNull(withoutHex.color());

        final var withHex = new LegacyAmpersandTextSerializer(true).serialize("&#ff0000Red");
        assertEquals("Red", PlainTextComponentSerializer.plainText().serialize(withHex));
        assertEquals(TextColor.color(0xFF0000), withHex.color());
        assertTrue(TextSerializers.legacyAmpersand(true) == TextSerializers.legacyAmpersand(true));
        assertTrue(TextSerializers.legacyAmpersand() == TextSerializers.legacyAmpersand(false));
    }

}
