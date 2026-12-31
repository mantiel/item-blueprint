package team.bytephoria.itemblueprint.component;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.context.BlueprintContext;

/**
 * A compiled component that mutates an item stack at build time. Components that do not apply to
 * the item's metadata (for example a trim on a non-armor item) should do nothing.
 */
@FunctionalInterface
public interface CompiledComponent {

    /**
     * Applies this component to the item stack.
     *
     * @param itemStack item stack being built
     * @param context build-time placeholder context
     */
    void apply(
            final @NotNull ItemStack itemStack,
            final @NotNull BlueprintContext context
    );

}
