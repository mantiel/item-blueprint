package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.bytephoria.itemblueprint.base.ItemBase;
import team.bytephoria.itemblueprint.base.ItemBaseRegistry;
import team.bytephoria.itemblueprint.base.builtin.MaterialBase;
import team.bytephoria.itemblueprint.base.builtin.SkullBase;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Catalog of the built-in item bases. Each constant can be registered individually or enabled
 * through a {@link BuiltinPreset}.
 */
public enum BuiltinBase {

    /** Builds items from a Bukkit material name. */
    MATERIAL("material", MaterialBase::new),

    /** Builds player heads from a player name, base64 payload or texture id. */
    SKULL("skull", SkullBase::new);

    private final @NotNull String id;
    private final @NotNull Supplier<ItemBase> factory;

    BuiltinBase(final @NotNull String id, final @NotNull Supplier<ItemBase> factory) {
        this.id = id;
        this.factory = factory;
    }

    /**
     * Returns the configuration type id of this base.
     *
     * @return the type id
     */
    public @NotNull String id() {
        return this.id;
    }

    /**
     * Creates a new instance of this base.
     *
     * @return a new base instance
     */
    public @NotNull ItemBase create() {
        return this.factory.get();
    }

    /**
     * Registers this base in the given base registry.
     *
     * @param registry target base registry
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull ItemBaseRegistry registry) {
        Objects.requireNonNull(registry, "registry").register(this.id, this.create());
    }

    /**
     * Registers this base in the given blueprint registry.
     *
     * @param registry target blueprint registry
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull ItemBlueprintRegistry registry) {
        this.register(Objects.requireNonNull(registry, "registry").bases());
    }

    /**
     * Finds the built-in base matching an id, ignoring case and surrounding whitespace.
     *
     * @param id base type id
     * @return the matching built-in base, or {@code null}
     */
    public static @Nullable BuiltinBase fromId(final @Nullable String id) {
        if (id == null) {
            return null;
        }
        final String normalized = id.trim().toLowerCase(Locale.ROOT);
        for (final BuiltinBase value : values()) {
            if (value.id.equals(normalized)) {
                return value;
            }
        }
        return null;
    }
}
