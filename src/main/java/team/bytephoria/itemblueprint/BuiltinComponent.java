package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.component.ItemComponentRegistry;
import team.bytephoria.itemblueprint.component.builtin.AttributesComponent;
import team.bytephoria.itemblueprint.component.builtin.BannerPatternsComponent;
import team.bytephoria.itemblueprint.component.builtin.BookComponent;
import team.bytephoria.itemblueprint.component.builtin.CustomDataComponent;
import team.bytephoria.itemblueprint.component.builtin.DyedColorComponent;
import team.bytephoria.itemblueprint.component.builtin.EnchantmentsComponent;
import team.bytephoria.itemblueprint.component.builtin.FireworkComponent;
import team.bytephoria.itemblueprint.component.builtin.FireworkEffectComponent;
import team.bytephoria.itemblueprint.component.builtin.FoodComponent;
import team.bytephoria.itemblueprint.component.builtin.PotionComponent;
import team.bytephoria.itemblueprint.component.builtin.ToolComponent;
import team.bytephoria.itemblueprint.component.builtin.TrimComponent;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * Catalog of the built-in item components. Register only the components a server needs, or enable
 * a group of them with a {@link BuiltinPreset}.
 */
public enum BuiltinComponent {

    /** Applies item or stored-book enchantments. */
    ENCHANTMENTS("enchantments", options -> new EnchantmentsComponent()),

    /** Applies attribute modifiers with generated or explicit ids. */
    ATTRIBUTES("attributes", options -> new AttributesComponent(options.namespace())),

    /** Applies armor trims. */
    TRIM("trim", options -> new TrimComponent()),

    /** Applies a hex color to leather armor. */
    DYED_COLOR("dyed-color", options -> new DyedColorComponent()),

    /** Applies banner patterns. */
    BANNER_PATTERNS("banner-patterns", options -> new BannerPatternsComponent()),

    /** Applies base potion type, color and custom effects. */
    POTION("potion", options -> new PotionComponent()),

    /** Stores scalar string values in the persistent data container. */
    CUSTOM_DATA("custom-data", options -> new CustomDataComponent(options.namespace())),

    /** Configures written book title, author, pages and generation. */
    BOOK("book", options -> new BookComponent(options.textSerializer())),

    /** Configures firework rocket power and effects. */
    FIREWORK("firework", options -> new FireworkComponent()),

    /** Configures a firework star effect. */
    FIREWORK_EFFECT("firework-effect", options -> new FireworkEffectComponent()),

    /** Configures the food data component. */
    FOOD("food", options -> new FoodComponent()),

    /** Configures the tool data component. */
    TOOL("tool", options -> new ToolComponent());

    private final @NotNull String id;
    private final @NotNull Function<ItemBlueprintOptions, ItemComponent> factory;

    BuiltinComponent(
            final @NotNull String id,
            final @NotNull Function<ItemBlueprintOptions, ItemComponent> factory
    ) {
        this.id = id;
        this.factory = factory;
    }

    /**
     * Returns the configuration component id.
     *
     * @return the component id
     */
    public @NotNull String id() {
        return this.id;
    }

    /**
     * Creates a new instance using default options.
     *
     * @return a new component instance
     */
    public @NotNull ItemComponent create() {
        return this.create(ItemBlueprintOptions.defaults());
    }

    /**
     * Creates a new instance using the given registry options.
     *
     * @param options registry options
     * @return a new component instance
     */
    public @NotNull ItemComponent create(final @NotNull ItemBlueprintOptions options) {
        return this.factory.apply(Objects.requireNonNull(options, "options"));
    }

    /**
     * Registers this component in the given component registry using default options.
     *
     * @param registry target component registry
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull ItemComponentRegistry registry) {
        this.register(registry, ItemBlueprintOptions.defaults());
    }

    /**
     * Registers this component in the given component registry using the provided options.
     *
     * @param registry target component registry
     * @param options registry options
     * @throws IllegalStateException if the id is already registered
     */
    public void register(
            final @NotNull ItemComponentRegistry registry,
            final @NotNull ItemBlueprintOptions options
    ) {
        Objects.requireNonNull(registry, "registry").register(this.id, this.create(options));
    }

    /**
     * Registers this component in the given blueprint registry using its options.
     *
     * @param registry target blueprint registry
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull ItemBlueprintRegistry registry) {
        final ItemBlueprintRegistry target = Objects.requireNonNull(registry, "registry");
        this.register(target.components(), target.options());
    }

    /**
     * Finds the built-in component matching an id, ignoring case and surrounding whitespace.
     *
     * @param id component id
     * @return the matching built-in component, or {@code null}
     */
    public static @Nullable BuiltinComponent fromId(final @Nullable String id) {
        if (id == null) {
            return null;
        }

        final String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (final BuiltinComponent value : values()) {
            if (value.id.equals(normalized)) {
                return value;
            }
        }

        return null;
    }
}
