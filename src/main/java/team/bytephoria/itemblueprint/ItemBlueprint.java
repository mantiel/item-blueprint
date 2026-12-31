package team.bytephoria.itemblueprint;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A compiled, immutable item blueprint. Building is cheap and thread-safe as long as the base and
 * components produce independent item stacks.
 */
public final class ItemBlueprint {

    private final @NotNull CompiledBase base;
    private final @NotNull List<CompiledComponent> stages;

    ItemBlueprint(
            final @NotNull CompiledBase base,
            final @NotNull CompiledComponent commonFields,
            final @NotNull List<CompiledComponent> components
    ) {
        this.base = Objects.requireNonNull(base, "base");
        Objects.requireNonNull(commonFields, "commonFields");
        Objects.requireNonNull(components, "components");

        final List<CompiledComponent> allStages = new ArrayList<>(components.size() + 1);
        allStages.add(commonFields);
        allStages.addAll(components);
        this.stages = List.copyOf(allStages);
    }

    /**
     * Builds a fresh item stack, resolving placeholders from the given context.
     * <p>
     * Consecutive {@link CompiledMetaComponent} stages share a single item meta copy, which is
     * written back with one {@code setItemMeta} call when at least one stage reports a modification.
     * Legacy {@link CompiledComponent} stages flush any pending meta and discard the shared copy
     * before running so application order is preserved.
     *
     * @param context placeholder context, use {@link BlueprintContext#empty()} when not needed
     * @return the built item stack
     */
    public @NotNull ItemStack build(final @NotNull BlueprintContext context) {
        Objects.requireNonNull(context, "context");

        final ItemStack itemStack = this.base.build(context);

        ItemMeta sharedMeta = null;
        boolean metaDirty = false;

        for (final CompiledComponent stage : this.stages) {
            if (stage instanceof final CompiledMetaComponent metaStage) {
                if (sharedMeta == null) {
                    sharedMeta = itemStack.getItemMeta();
                    if (sharedMeta == null) {
                        continue;
                    }
                }

                if (metaStage.applyMeta(itemStack, sharedMeta, context)) {
                    metaDirty = true;
                }

                continue;
            }

            if (metaDirty) {
                itemStack.setItemMeta(sharedMeta);
            }

            sharedMeta = null;
            metaDirty = false;
            stage.apply(itemStack, context);
        }

        if (metaDirty) {
            itemStack.setItemMeta(sharedMeta);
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
