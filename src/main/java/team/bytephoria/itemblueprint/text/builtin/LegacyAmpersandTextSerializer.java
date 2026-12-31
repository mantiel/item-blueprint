package team.bytephoria.itemblueprint.text.builtin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;

import java.util.Objects;

/**
 * Parses legacy {@code &}-prefixed formatting codes (for example {@code &a}, {@code &l}) into
 * Adventure components.
 * <p>
 * Hex colors in the {@code &#RRGGBB} format are disabled by default to match vanilla legacy
 * behavior; enable them with {@link #LegacyAmpersandTextSerializer(boolean)}.
 */
public final class LegacyAmpersandTextSerializer implements TextSerializer {

    private final @NotNull LegacyComponentSerializer delegate;
    private final boolean hexColors;

    /**
     * Creates a serializer without hex color support.
     */
    public LegacyAmpersandTextSerializer() {
        this(false);
    }

    /**
     * Creates a serializer with optional {@code &#RRGGBB} hex color support.
     *
     * @param hexColors whether hex colors are parsed
     */
    public LegacyAmpersandTextSerializer(final boolean hexColors) {
        final LegacyComponentSerializer.Builder builder = LegacyComponentSerializer.builder().character('&');
        if (hexColors) {
            builder.hexColors();
        } else {
            // Adventure accepts '#' hex sequences on deserialization regardless of hexColors(),
            // so disable the hex character explicitly when hex colors are opted out.
            builder.hexCharacter('\0');
        }

        this.delegate = builder.build();
        this.hexColors = hexColors;
    }

    @Override
    public @NotNull Component serialize(final @NotNull String raw) {
        return this.delegate.deserialize(Objects.requireNonNull(raw, "raw"));
    }

    @Override
    public String toString() {
        return "LegacyAmpersandTextSerializer[hexColors=" + this.hexColors + "]";
    }

}
