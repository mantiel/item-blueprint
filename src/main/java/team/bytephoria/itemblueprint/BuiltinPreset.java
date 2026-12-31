package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Objects;
import java.util.Set;

/**
 * Named groups of built-in bases and components that can be enabled together.
 * <p>
 * Presets are opt-in: create a registry with {@link ItemBlueprintRegistry#builder()} and add the
 * presets or individual {@link BuiltinComponent} constants you need. Applying a preset only
 * registers entries that are not already present, so custom registrations are never overwritten.
 */
public enum BuiltinPreset {

    /** Bases and components enabled by {@link ItemBlueprintRegistry#create()}. */
    BASIC(
            Set.of(BuiltinBase.MATERIAL, BuiltinBase.SKULL),
            Set.of(
                    BuiltinComponent.ENCHANTMENTS,
                    BuiltinComponent.ATTRIBUTES,
                    BuiltinComponent.TRIM,
                    BuiltinComponent.DYED_COLOR,
                    BuiltinComponent.BANNER_PATTERNS,
                    BuiltinComponent.POTION,
                    BuiltinComponent.CUSTOM_DATA
            )
    ),
    /** Every basic base and component plus the optional components for books, fireworks, food and tools. */
    EXTENDED(
            Set.of(BuiltinBase.MATERIAL, BuiltinBase.SKULL),
            Set.of(
                    BuiltinComponent.ENCHANTMENTS,
                    BuiltinComponent.ATTRIBUTES,
                    BuiltinComponent.TRIM,
                    BuiltinComponent.DYED_COLOR,
                    BuiltinComponent.BANNER_PATTERNS,
                    BuiltinComponent.POTION,
                    BuiltinComponent.CUSTOM_DATA,
                    BuiltinComponent.BOOK,
                    BuiltinComponent.FIREWORK,
                    BuiltinComponent.FIREWORK_EFFECT,
                    BuiltinComponent.FOOD,
                    BuiltinComponent.TOOL
            )
    ),
    /** Every built-in base and component. */
    ALL(
            Set.of(BuiltinBase.MATERIAL, BuiltinBase.SKULL),
            Set.of(
                    BuiltinComponent.ENCHANTMENTS,
                    BuiltinComponent.ATTRIBUTES,
                    BuiltinComponent.TRIM,
                    BuiltinComponent.DYED_COLOR,
                    BuiltinComponent.BANNER_PATTERNS,
                    BuiltinComponent.POTION,
                    BuiltinComponent.CUSTOM_DATA,
                    BuiltinComponent.BOOK,
                    BuiltinComponent.FIREWORK,
                    BuiltinComponent.FIREWORK_EFFECT,
                    BuiltinComponent.FOOD,
                    BuiltinComponent.TOOL
            )
    );

    private final @NotNull Set<BuiltinBase> bases;
    private final @NotNull Set<BuiltinComponent> components;

    BuiltinPreset(
            final @NotNull Set<BuiltinBase> bases,
            final @NotNull Set<BuiltinComponent> components
    ) {
        this.bases = Set.copyOf(bases);
        this.components = Set.copyOf(components);
    }

    /**
     * Returns the built-in bases included in this preset.
     *
     * @return immutable set of bases
     */
    public @NotNull @Unmodifiable Set<BuiltinBase> bases() {
        return this.bases;
    }

    /**
     * Returns the built-in components included in this preset.
     *
     * @return immutable set of components
     */
    public @NotNull @Unmodifiable Set<BuiltinComponent> components() {
        return this.components;
    }

    /**
     * Registers every missing base and component of this preset into the given registry.
     * <p>
     * Entries already registered in the registry are left untouched, making this method safe to
     * call after custom registrations or when combining presets.
     *
     * @param registry target blueprint registry
     */
    public void apply(final @NotNull ItemBlueprintRegistry registry) {
        final ItemBlueprintRegistry target = Objects.requireNonNull(registry, "registry");
        for (final BuiltinBase base : this.bases) {
            if (!target.bases().isRegistered(base.id())) {
                base.register(target.bases());
            }
        }
        for (final BuiltinComponent component : this.components) {
            if (!target.components().isRegistered(component.id())) {
                component.register(target.components(), target.options());
            }
        }
    }

    /**
     * Returns a human-readable hint describing how to enable a built-in base.
     *
     * @param base built-in base
     * @return hint mentioning the catalog entry and presets that include it
     */
    public static @NotNull String baseEnableHint(final @NotNull BuiltinBase base) {
        final StringBuilder presets = new StringBuilder();
        for (final BuiltinPreset preset : values()) {
            if (!preset.bases.contains(base)) {
                continue;
            }
            appendPreset(presets, preset);
        }
        return formatHint("BuiltinBase." + base.name(), presets);
    }

    /**
     * Returns a human-readable hint describing how to enable a built-in component.
     *
     * @param component built-in component
     * @return hint mentioning the catalog entry and presets that include it
     */
    public static @NotNull String componentEnableHint(final @NotNull BuiltinComponent component) {
        final StringBuilder presets = new StringBuilder();
        for (final BuiltinPreset preset : values()) {
            if (!preset.components.contains(component)) {
                continue;
            }
            appendPreset(presets, preset);
        }
        return formatHint("BuiltinComponent." + component.name(), presets);
    }

    private static void appendPreset(final @NotNull StringBuilder builder, final BuiltinPreset preset) {
        if (!builder.isEmpty()) {
            builder.append(" and ");
        }

        builder.append("BuiltinPreset.").append(preset.name());
    }

    @Contract(pure = true)
    private static @NotNull String formatHint(final @NotNull String catalogEntry, final @NotNull StringBuilder presets) {
        return presets.isEmpty()
                ? catalogEntry
                : catalogEntry + " (included in " + presets + ")";
    }
}
