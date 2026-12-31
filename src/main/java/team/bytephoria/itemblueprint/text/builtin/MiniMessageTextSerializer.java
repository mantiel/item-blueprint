package team.bytephoria.itemblueprint.text.builtin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;

/**
 * Serializes text using Adventure's MiniMessage format.
 */
public final class MiniMessageTextSerializer implements TextSerializer {

    /**
     * Creates a new MiniMessageTextSerializer.
     */
    public MiniMessageTextSerializer() { }


    @Override
    public @NotNull Component serialize(final @NotNull String raw) {
        return MiniMessage.miniMessage().deserialize(raw);
    }

}
