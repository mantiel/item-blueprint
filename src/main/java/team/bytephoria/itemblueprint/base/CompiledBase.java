package team.bytephoria.itemblueprint.base;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.context.BlueprintContext;

@FunctionalInterface
public interface CompiledBase {

    @NotNull ItemStack build(
            final @NotNull BlueprintContext context
    );

}
