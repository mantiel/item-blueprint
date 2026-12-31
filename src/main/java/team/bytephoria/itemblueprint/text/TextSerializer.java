package team.bytephoria.itemblueprint.text;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * Converts a raw text string (already placeholder-resolved) into an Adventure component.
 */
@FunctionalInterface
public interface TextSerializer {

    /**
     * Serializes raw text into a component.
     *
     * @param raw raw text, never {@code null}
     * @return the serialized component
     */
    @NotNull Component serialize(
            final @NotNull String raw
    );

}
