package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.base.ItemBase;
import team.bytephoria.itemblueprint.base.ItemBaseRegistry;
import team.bytephoria.itemblueprint.common.CommonFieldsParser;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.component.ItemComponentRegistry;
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.lang.System.Logger;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Entry point of the library: owns the registered item bases and components and compiles YAML
 * nodes into reusable {@link ItemBlueprint}s.
 * <p>
 * The static {@code create(...)} factories register the {@link BuiltinPreset#BASIC} preset. Use
 * {@link #builder()} to choose presets, individual built-ins or custom registrations explicitly.
 */
public final class ItemBlueprintRegistry {

    private static final Logger LOGGER = System.getLogger("item-blueprint");
    private static final @NotNull Set<String> SHARED_ITEM_FIELDS;

    static {
        final Set<String> fields = new HashSet<>(CommonFieldsParser.fieldNames());
        fields.add("type");
        fields.add("components");
        SHARED_ITEM_FIELDS = Set.copyOf(fields);
    }

    private final @NotNull ItemBaseRegistry bases = new ItemBaseRegistry();
    private final @NotNull ItemComponentRegistry components = new ItemComponentRegistry();
    private final @NotNull ItemBlueprintOptions options;

    private ItemBlueprintRegistry(final @NotNull ItemBlueprintOptions options) {
        this.options = Objects.requireNonNull(options, "options");
    }

    /**
     * Creates a registry with the {@link BuiltinPreset#BASIC} bases and components and default
     * options.
     *
     * @return a new registry
     */
    @Contract(" -> new")
    public static @NotNull ItemBlueprintRegistry create() {
        return builder().preset(BuiltinPreset.BASIC).build();
    }

    /**
     * Creates a registry with the basic bases and components and a custom text serializer.
     *
     * @param textSerializer serializer used for names, item names, lore and book pages
     * @return a new registry
     */
    @Contract("_ -> new")
    public static @NotNull ItemBlueprintRegistry create(final @NotNull TextSerializer textSerializer) {
        return builder()
                .preset(BuiltinPreset.BASIC)
                .textSerializer(textSerializer)
                .build();
    }

    /**
     * Creates a registry with the basic bases and components and custom options.
     *
     * @param options registry options
     * @return a new registry
     */
    @Contract("_ -> new")
    public static @NotNull ItemBlueprintRegistry create(final @NotNull ItemBlueprintOptions options) {
        return builder()
                .preset(BuiltinPreset.BASIC)
                .options(options)
                .build();
    }

    /**
     * Creates an empty registry builder with no built-ins registered.
     * <p>
     * Add built-ins with {@link Builder#preset(BuiltinPreset...)},
     * {@link Builder#component(BuiltinComponent...)}, {@link Builder#base(BuiltinBase...)} or
     * register custom implementations with {@link Builder#component(String, ItemComponent)} and
     * {@link Builder#base(String, ItemBase)}.
     *
     * @return a new registry builder
     */
    @Contract(" -> new")
    public static @NotNull Builder builder() {
        return new Builder();
    }

    /**
     * Removes all registered bases and components.
     */
    public void clear() {
        this.bases.clear();
        this.components.clear();
    }

    /**
     * Clears registrations and registers the {@link BuiltinPreset#BASIC} preset again, honoring the
     * registry options.
     */
    public void resetToDefaults() {
        this.clear();
        BuiltinPreset.BASIC.apply(this);
    }

    /**
     * Returns the top-level item field names understood by the registry and common field parser.
     * <p>
     * This includes {@code type}, {@code components} and every field parsed by
     * {@link CommonFieldsParser}. Base-specific fields (such as {@code material}, {@code source}
     * or custom base keys) are not included because they depend on the registered base.
     *
     * @return immutable set of shared item field names
     */
    public static @NotNull @Unmodifiable Set<String> sharedItemFieldNames() {
        return SHARED_ITEM_FIELDS;
    }

    /**
     * Returns the options this registry was created with.
     *
     * @return the options
     */
    public @NotNull ItemBlueprintOptions options() {
        return this.options;
    }

    /**
     * Returns the mutable item base registry.
     *
     * @return the base registry
     */
    public @NotNull ItemBaseRegistry bases() {
        return this.bases;
    }

    /**
     * Returns the mutable item component registry.
     *
     * @return the component registry
     */
    public @NotNull ItemComponentRegistry components() {
        return this.components;
    }

    /**
     * Compiles an item node. The returned blueprint is immutable and can be built repeatedly.
     *
     * @param itemNode root node of the item blueprint
     * @return the compiled blueprint or a path-aware error
     */
    public @NotNull BlueprintResponse<ItemBlueprint> compile(final @NotNull ConfigurationNode itemNode) {
        Objects.requireNonNull(itemNode, "itemNode");

        final BlueprintResponse<CompiledBase> baseResponse = this.bases.compile(itemNode);
        if (!baseResponse.isSuccess()) {
            return baseResponse.propagate("");
        }

        final TextSerializer textSerializer = this.options.textSerializer();
        final BlueprintResponse<CompiledComponent> commonFieldsResponse = CommonFieldsParser.compile(itemNode, textSerializer);
        if (!commonFieldsResponse.isSuccess()) {
            return commonFieldsResponse.propagate("");
        }

        final BlueprintResponse<List<CompiledComponent>> componentsResponse = this.compileComponents(itemNode.node("components"));
        if (!componentsResponse.isSuccess()) {
            return componentsResponse.propagate("components");
        }

        return BlueprintResponse.success(new ItemBlueprint(
                baseResponse.value(),
                commonFieldsResponse.value(),
                componentsResponse.value()
        ));
    }

    private @NotNull BlueprintResponse<List<CompiledComponent>> compileComponents(final @NotNull ConfigurationNode componentsNode) {
        if (ConfigNodes.isAbsent(componentsNode)) {
            return BlueprintResponse.success(List.of());
        }
        if (!componentsNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "Field 'components' must be a map of component ids to configuration values."
            );
        }

        final List<CompiledComponent> compiled = new ArrayList<>();
        final Set<String> seenIds = new HashSet<>();

        for (final Map.Entry<Object, ? extends ConfigurationNode> entry : componentsNode.childrenMap().entrySet()) {
            final String id = String.valueOf(entry.getKey());
            final String normalizedId = id.trim().toLowerCase(Locale.ROOT);
            if (!seenIds.add(normalizedId)) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        id,
                        "Duplicate item component '" + id + "' (component ids are case-insensitive)."
                );
            }

            final BlueprintResponse<CompiledComponent> response = this.components.compile(id, entry.getValue());
            if (!response.isSuccess()) {
                if (response.result() == BlueprintResult.UNKNOWN_TYPE) {
                    final BuiltinComponent builtin = BuiltinComponent.fromId(id);
                    if (!this.options.strictComponents()) {
                        LOGGER.log(Logger.Level.WARNING, builtin != null
                                ? "Skipping unregistered built-in item component '" + id + "' (enable it with "
                                        + BuiltinPreset.componentEnableHint(builtin) + ")."
                                : "Skipping unknown item component '" + id + "' (is the owning plugin loaded?).");
                        continue;
                    }
                    if (builtin != null) {
                        return BlueprintResponse.error(
                                BlueprintResult.UNKNOWN_TYPE,
                                id,
                                "Unknown item component '" + id + "'. Built-in component '" + builtin.id()
                                        + "' is not registered; enable it with "
                                        + BuiltinPreset.componentEnableHint(builtin) + "."
                        );
                    }
                }

                return response.propagate(id);
            }

            compiled.add(response.value());
        }

        return BlueprintResponse.success(List.copyOf(compiled));
    }

    /**
     * Fluent builder for {@link ItemBlueprintRegistry}. Starts empty: no bases or components are
     * registered until a preset, a built-in or a custom registration is added.
     */
    public static final class Builder {

        private final @NotNull ItemBlueprintOptions.Builder optionsBuilder = ItemBlueprintOptions.builder();
        private final @NotNull Set<BuiltinBase> builtinBases = EnumSet.noneOf(BuiltinBase.class);
        private final @NotNull Set<BuiltinComponent> builtinComponents = EnumSet.noneOf(BuiltinComponent.class);
        private final @NotNull List<BaseRegistration> customBases = new ArrayList<>();
        private final @NotNull List<ComponentRegistration> customComponents = new ArrayList<>();

        private Builder() { }

        /**
         * Copies all options from an immutable options object.
         *
         * @param options source options
         * @return this builder
         */
        public @NotNull Builder options(final @NotNull ItemBlueprintOptions options) {
            final ItemBlueprintOptions value = Objects.requireNonNull(options, "options");
            this.optionsBuilder
                    .textSerializer(value.textSerializer())
                    .namespace(value.namespace())
                    .strictComponents(value.strictComponents());
            return this;
        }

        /**
         * Sets the serializer used for names, item names, lore and book pages.
         *
         * @param textSerializer text serializer
         * @return this builder
         */
        public @NotNull Builder textSerializer(final @NotNull TextSerializer textSerializer) {
            this.optionsBuilder.textSerializer(textSerializer);
            return this;
        }

        /**
         * Sets the namespace used for generated keys such as attribute modifiers and custom data.
         *
         * @param namespace lowercase namespace matching {@code [a-z0-9._-]+}
         * @return this builder
         */
        public @NotNull Builder namespace(final @NotNull String namespace) {
            this.optionsBuilder.namespace(namespace);
            return this;
        }

        /**
         * Sets whether unknown component ids fail compilation.
         *
         * @param strictComponents {@code true} to report unknown components as errors
         * @return this builder
         */
        public @NotNull Builder strictComponents(final boolean strictComponents) {
            this.optionsBuilder.strictComponents(strictComponents);
            return this;
        }

        /**
         * Configures the registry to log and skip unknown component ids instead of failing.
         *
         * @return this builder
         */
        public @NotNull Builder lenientComponents() {
            this.optionsBuilder.lenientComponents();
            return this;
        }

        /**
         * Adds all bases and components from the given presets.
         *
         * @param presets presets to enable
         * @return this builder
         */
        public @NotNull Builder preset(final @NotNull BuiltinPreset... presets) {
            Objects.requireNonNull(presets, "presets");
            for (final BuiltinPreset preset : presets) {
                final BuiltinPreset value = Objects.requireNonNull(preset, "preset");
                this.builtinBases.addAll(value.bases());
                this.builtinComponents.addAll(value.components());
            }
            return this;
        }

        /**
         * Enables individual built-in components.
         *
         * @param components built-in components
         * @return this builder
         */
        public @NotNull Builder component(final @NotNull BuiltinComponent... components) {
            Objects.requireNonNull(components, "components");
            for (final BuiltinComponent component : components) {
                this.builtinComponents.add(Objects.requireNonNull(component, "component"));
            }
            return this;
        }

        /**
         * Enables individual built-in bases.
         *
         * @param bases built-in bases
         * @return this builder
         */
        public @NotNull Builder base(final @NotNull BuiltinBase... bases) {
            Objects.requireNonNull(bases, "bases");
            for (final BuiltinBase base : bases) {
                this.builtinBases.add(Objects.requireNonNull(base, "base"));
            }
            return this;
        }

        /**
         * Registers a custom component under the given id.
         * <p>
         * If the same id is selected as a built-in component, the custom component replaces it.
         *
         * @param id component id, case-insensitive
         * @param component component implementation
         * @return this builder
         */
        public @NotNull Builder component(final @NotNull String id, final @NotNull ItemComponent component) {
            this.customComponents.add(new ComponentRegistration(
                    Objects.requireNonNull(id, "id"),
                    Objects.requireNonNull(component, "component")
            ));
            return this;
        }

        /**
         * Registers a custom base under the given type id.
         * <p>
         * If the same id is selected as a built-in base, the custom base replaces it.
         *
         * @param id base type id, case-insensitive
         * @param base base implementation
         * @return this builder
         */
        public @NotNull Builder base(final @NotNull String id, final @NotNull ItemBase base) {
            this.customBases.add(new BaseRegistration(
                    Objects.requireNonNull(id, "id"),
                    Objects.requireNonNull(base, "base")
            ));
            return this;
        }

        /**
         * Builds the immutable registry with the selected bases and components.
         * <p>
         * Custom registrations are applied after built-ins. A custom base or component with the
         * same id as a selected built-in replaces that built-in, which makes it easy to override a
         * default implementation while keeping the rest of a preset.
         *
         * @return a new registry
         * @throws IllegalArgumentException if a custom registration has a blank id
         * @throws IllegalStateException if the same custom id is registered more than once
         */
        public @NotNull ItemBlueprintRegistry build() {
            final ItemBlueprintOptions options = this.optionsBuilder.build();
            final ItemBlueprintRegistry registry = new ItemBlueprintRegistry(options);

            final Set<String> customBaseIds = new HashSet<>();
            for (final BaseRegistration registration : this.customBases) {
                final String key = registration.id().trim().toLowerCase(Locale.ROOT);
                if (key.isEmpty()) {
                    throw new IllegalArgumentException("Item base id must not be blank.");
                }
                if (!customBaseIds.add(key)) {
                    throw new IllegalStateException("Item base '" + key + "' is already registered.");
                }
            }

            final Set<String> customComponentIds = new HashSet<>();
            for (final ComponentRegistration registration : this.customComponents) {
                final String key = registration.id().trim().toLowerCase(Locale.ROOT);
                if (key.isEmpty()) {
                    throw new IllegalArgumentException("Item component id must not be blank.");
                }
                if (!customComponentIds.add(key)) {
                    throw new IllegalStateException("Item component '" + key + "' is already registered.");
                }
            }

            for (final BuiltinBase base : this.builtinBases) {
                if (!customBaseIds.contains(base.id())) {
                    base.register(registry.bases());
                }
            }
            for (final BuiltinComponent component : this.builtinComponents) {
                if (!customComponentIds.contains(component.id())) {
                    component.register(registry.components(), options);
                }
            }
            for (final BaseRegistration registration : this.customBases) {
                registry.bases().register(registration.id(), registration.base());
            }
            for (final ComponentRegistration registration : this.customComponents) {
                registry.components().register(registration.id(), registration.component());
            }
            return registry;
        }

        private record BaseRegistration(@NotNull String id, @NotNull ItemBase base) { }

        private record ComponentRegistration(@NotNull String id, @NotNull ItemComponent component) { }
    }
}
