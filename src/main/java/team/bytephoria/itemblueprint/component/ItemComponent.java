package team.bytephoria.itemblueprint.component;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;

@FunctionalInterface
public interface ItemComponent {

    @NotNull BlueprintResponse<CompiledComponent> compile(
            final @NotNull ConfigurationNode configurationNode
    );

}
