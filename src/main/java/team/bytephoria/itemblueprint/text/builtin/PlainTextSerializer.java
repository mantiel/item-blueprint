package team.bytephoria.itemblueprint.text.builtin;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;

public final class PlainTextSerializer implements TextSerializer {

    @Override
    public @NotNull Component serialize(final @NotNull String raw) {
        return Component.text(raw);
    }
}
