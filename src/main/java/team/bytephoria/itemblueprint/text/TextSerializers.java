package team.bytephoria.itemblueprint.text;

import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.builtin.LegacyAmpersandTextSerializer;
import team.bytephoria.itemblueprint.text.builtin.MiniMessageTextSerializer;
import team.bytephoria.itemblueprint.text.builtin.PlainTextSerializer;

/**
 * Factory for the built-in {@link TextSerializer} implementations.
 */
public final class TextSerializers {

    private static final @NotNull TextSerializer MINI_MESSAGE = new MiniMessageTextSerializer();
    private static final @NotNull TextSerializer LEGACY_AMPERSAND = new LegacyAmpersandTextSerializer(false);
    private static final @NotNull TextSerializer LEGACY_AMPERSAND_HEX = new LegacyAmpersandTextSerializer(true);
    private static final @NotNull TextSerializer PLAIN = new PlainTextSerializer();

    private TextSerializers() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Returns the default MiniMessage serializer.
     *
     * @return a shared MiniMessage serializer
     */
    public static @NotNull TextSerializer miniMessage() {
        return MINI_MESSAGE;
    }

    /**
     * Returns a serializer for {@code &}-prefixed legacy formatting codes without hex colors.
     *
     * @return a shared legacy ampersand serializer
     */
    public static @NotNull TextSerializer legacyAmpersand() {
        return LEGACY_AMPERSAND;
    }

    /**
     * Returns a serializer for {@code &}-prefixed legacy formatting codes.
     *
     * @param hexColors whether {@code &#RRGGBB} hex colors are supported
     * @return a shared legacy ampersand serializer
     */
    public static @NotNull TextSerializer legacyAmpersand(final boolean hexColors) {
        return hexColors ? LEGACY_AMPERSAND_HEX : LEGACY_AMPERSAND;
    }

    /**
     * Returns a serializer that renders the raw text without any formatting.
     *
     * @return a shared plain text serializer
     */
    public static @NotNull TextSerializer plain() {
        return PLAIN;
    }

}
