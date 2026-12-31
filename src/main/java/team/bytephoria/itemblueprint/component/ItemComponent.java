package team.bytephoria.itemblueprint.component;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;

/**
 * SPI for item components. Each component compiles its own section of the {@code components} map.
 */
@FunctionalInterface
public interface ItemComponent {

    /**
     * Compiles the component configuration. Error paths should be relative to the component
     * value; the registry prefixes the component id.
     *
     * @param configurationNode value node for this component
     * @return the compiled component, or an error
     */
    @NotNull BlueprintResponse<CompiledComponent> compile(
            final @NotNull ConfigurationNode configurationNode
    );

}
