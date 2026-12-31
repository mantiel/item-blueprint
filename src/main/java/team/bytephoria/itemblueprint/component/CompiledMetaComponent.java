package team.bytephoria.itemblueprint.component;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.context.BlueprintContext;

/**
 * A compiled component that mutates the item's {@link ItemMeta}. Implementing this interface allows
 * {@link team.bytephoria.itemblueprint.ItemBlueprint} to share one {@code getItemMeta}/{@code
 * setItemMeta} cycle across consecutive meta components instead of cloning the meta for each one.
 * <p>
 * The default {@link #apply(ItemStack, BlueprintContext)} implementation performs a single meta
 * cycle, so components are still usable directly by callers that only know about
 * {@link CompiledComponent}.
 */
public interface CompiledMetaComponent extends CompiledComponent {

    /**
     * Applies this component to the shared item meta. The caller persists the meta once after all
     * consecutive meta components have run.
     *
     * @param itemStack item stack being built
     * @param meta item meta to mutate
     * @param context build-time placeholder context
     * @return {@code true} if the meta was modified and must be written back to the item stack
     */
    boolean applyMeta(
            final @NotNull ItemStack itemStack,
            final @NotNull ItemMeta meta,
            final @NotNull BlueprintContext context
    );

    @Override
    default void apply(
            final @NotNull ItemStack itemStack,
            final @NotNull BlueprintContext context
    ) {
        final ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) {
            return;
        }

        if (this.applyMeta(itemStack, meta, context)) {
            itemStack.setItemMeta(meta);
        }
    }

}
