package team.bytephoria.itemblueprint.base;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;

/**
 * SPI for item bases. A base decides how an item skeleton is created (for example from a
 * {@code material} or a skull profile).
 */
@FunctionalInterface
public interface ItemBase {

    /**
     * Compiles the base configuration.
     *
     * @param node root item node
     * @return the compiled base, or an error with a path relative to the item root
     */
    @NotNull BlueprintResponse<CompiledBase> compile(
            final @NotNull ConfigurationNode node
    );
}
