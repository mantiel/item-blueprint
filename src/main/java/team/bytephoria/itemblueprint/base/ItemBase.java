package team.bytephoria.itemblueprint.base;

import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;

@FunctionalInterface
public interface ItemBase {

    @NotNull BlueprintResponse<CompiledBase> compile(
            final @NotNull ConfigurationNode node
    );
}
