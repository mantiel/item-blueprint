package team.bytephoria.itemblueprint;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;

import java.util.List;
import java.util.Objects;

/**
 * A compiled, immutable item blueprint. Building is cheap and thread-safe as long as the base and
 * components produce independent item stacks.
 */
public final class ItemBlueprint {

    private final @NotNull CompiledBase base;
    private final @NotNull CompiledComponent commonFields;
    private final @NotNull List<CompiledComponent> components;

    ItemBlueprint(
            final @NotNull CompiledBase base,
            final @NotNull CompiledComponent commonFields,
            final @NotNull List<CompiledComponent> components
    ) {
        this.base = Objects.requireNonNull(base, "base");
        this.commonFields = Objects.requireNonNull(commonFields, "commonFields");
        this.components = List.copyOf(Objects.requireNonNull(components, "components"));
    }

    /**
     * Builds a fresh item stack, resolving placeholders from the given context.
     *
     * @param context placeholder context, use {@link BlueprintContext#empty()} when not needed
     * @return the built item stack
     */
    public @NotNull ItemStack build(final @NotNull BlueprintContext context) {
        Objects.requireNonNull(context, "context");

        final ItemStack itemStack = this.base.build(context);

        this.commonFields.apply(itemStack, context);
        for (final CompiledComponent component : this.components) {
            component.apply(itemStack, context);
        }

        return itemStack;
    }

    /**
     * Builds a fresh item stack with no placeholder values.
     *
     * @return the built item stack
     */
    public @NotNull ItemStack build() {
        return this.build(BlueprintContext.empty());
    }

}
