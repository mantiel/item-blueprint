package team.bytephoria.itemblueprint.base;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.context.BlueprintContext;

/**
 * A compiled item base that creates the initial item stack for a blueprint build.
 */
@FunctionalInterface
public interface CompiledBase {

    /**
     * Builds a fresh item stack.
     *
     * @param context build-time placeholder context
     * @return a new item stack
     */
    @NotNull ItemStack build(
            final @NotNull BlueprintContext context
    );

}
