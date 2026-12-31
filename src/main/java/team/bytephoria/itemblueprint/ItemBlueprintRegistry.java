package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.base.CompiledBase;
import team.bytephoria.itemblueprint.base.ItemBaseRegistry;
import team.bytephoria.itemblueprint.base.builtin.MaterialBase;
import team.bytephoria.itemblueprint.base.builtin.SkullBase;
import team.bytephoria.itemblueprint.common.CommonFieldsParser;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.ItemComponentRegistry;
import team.bytephoria.itemblueprint.component.builtin.AttributesComponent;
import team.bytephoria.itemblueprint.component.builtin.BannerPatternsComponent;
import team.bytephoria.itemblueprint.component.builtin.CustomDataComponent;
import team.bytephoria.itemblueprint.component.builtin.DyedColorComponent;
import team.bytephoria.itemblueprint.component.builtin.EnchantmentsComponent;
import team.bytephoria.itemblueprint.component.builtin.PotionComponent;
import team.bytephoria.itemblueprint.component.builtin.TrimComponent;
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.lang.System.Logger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Entry point of the library: owns the registered item bases and components and compiles YAML
 * nodes into reusable {@link ItemBlueprint}s.
 */
public final class ItemBlueprintRegistry {

    private static final Logger LOGGER = System.getLogger("item-blueprint");

    private final @NotNull ItemBaseRegistry bases = new ItemBaseRegistry();
    private final @NotNull ItemComponentRegistry components = new ItemComponentRegistry();
    private final @NotNull ItemBlueprintOptions options;

    private ItemBlueprintRegistry(final @NotNull ItemBlueprintOptions options) {
        this.options = Objects.requireNonNull(options, "options");
        this.registerDefaults();
    }

    /**
     * Creates a registry with the built-in bases and components and default options.
     *
     * @return a new registry
     */
    @Contract(" -> new")
    public static @NotNull ItemBlueprintRegistry create() {
        return new ItemBlueprintRegistry(ItemBlueprintOptions.defaults());
    }

    /**
     * Creates a registry with the built-in bases and components and a custom text serializer.
     *
     * @param textSerializer serializer used for names and lore
     * @return a new registry
     */
    @Contract("_ -> new")
    public static @NotNull ItemBlueprintRegistry create(final @NotNull TextSerializer textSerializer) {
        return new ItemBlueprintRegistry(ItemBlueprintOptions.builder()
                .textSerializer(textSerializer)
                .build());
    }

    /**
     * Creates a registry with the built-in bases and components and custom options.
     *
     * @param options registry options
     * @return a new registry
     */
    @Contract("_ -> new")
    public static @NotNull ItemBlueprintRegistry create(final @NotNull ItemBlueprintOptions options) {
        return new ItemBlueprintRegistry(options);
    }

    private void registerDefaults() {
        // Bases
        this.bases.register("material", new MaterialBase());
        this.bases.register("skull", new SkullBase());

        // Components
        final String namespace = this.options.namespace();
        this.components.register("enchantments", new EnchantmentsComponent());
        this.components.register("attributes", new AttributesComponent(namespace));
        this.components.register("trim", new TrimComponent());
        this.components.register("dyed-color", new DyedColorComponent());
        this.components.register("banner-patterns", new BannerPatternsComponent());
        this.components.register("potion", new PotionComponent());
        this.components.register("custom-data", new CustomDataComponent(namespace));
    }

    /**
     * Removes all registered bases and components.
     */
    public void clear() {
        this.bases.clear();
        this.components.clear();
    }

    /**
     * Clears registrations and registers the built-in bases and components again, honoring the
     * registry options.
     */
    public void resetToDefaults() {
        this.clear();
        this.registerDefaults();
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
                if (response.result() == BlueprintResult.UNKNOWN_TYPE && !this.options.strictComponents()) {
                    LOGGER.log(Logger.Level.WARNING, "Skipping unknown item component '" + id + "' (is the owning plugin loaded?).");
                    continue;
                }

                return response.propagate(id);
            }

            compiled.add(response.value());
        }

        return BlueprintResponse.success(List.copyOf(compiled));
    }

}
