package team.bytephoria.itemblueprint.text.builtin;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;

/**
 * Serializes raw text as an unformatted component.
 */
public final class PlainTextSerializer implements TextSerializer {

    /**
     * Creates a new PlainTextSerializer.
     */
    public PlainTextSerializer() { }


    @Override
    public @NotNull Component serialize(final @NotNull String raw) {
        return Component.text(raw);
    }
}
