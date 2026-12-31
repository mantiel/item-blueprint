package team.bytephoria.itemblueprint.base;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.BuiltinBase;
import team.bytephoria.itemblueprint.BuiltinPreset;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maps base type ids (matched case-insensitively) to {@link ItemBase} implementations.
 */
public final class ItemBaseRegistry {

    private final @NotNull Map<String, ItemBase> bases = new ConcurrentHashMap<>();

    /**
     * Creates an empty registry.
     */
    public ItemBaseRegistry() { }

    /**
     * Removes all registered bases.
     */
    public void clear() {
        this.bases.clear();
    }

    /**
     * Registers a base under the given id.
     *
     * @param id base type id, case-insensitive
     * @param base base implementation
     * @throws IllegalArgumentException if the id is blank
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull String id, final @NotNull ItemBase base) {
        final String key = normalize(id);
        if (key.isEmpty()) {
            throw new IllegalArgumentException("Item base id must not be blank.");
        }
        Objects.requireNonNull(base, "base");

        if (this.bases.putIfAbsent(key, base) != null) {
            throw new IllegalStateException("Item base '" + key + "' is already registered.");
        }
    }

    /**
     * Removes a base registration.
     *
     * @param id base type id
     */
    public void unregister(final @NotNull String id) {
        this.bases.remove(normalize(id));
    }

    /**
     * Checks whether a base is registered under the given id.
     *
     * @param id base type id
     * @return {@code true} if registered
     */
    public boolean isRegistered(final @NotNull String id) {
        return this.bases.containsKey(normalize(id));
    }

    /**
     * Returns the registered base ids.
     *
     * @return an immutable snapshot of registered ids
     */
    public @NotNull @Unmodifiable Set<String> registeredIds() {
        return Set.copyOf(this.bases.keySet());
    }

    private @Nullable ItemBase find(final @NotNull String id) {
        return this.bases.get(normalize(id));
    }

    /**
     * Resolves the {@code type} field (defaulting to {@code material}) and compiles the base.
     *
     * @param itemNode root item node
     * @return the compiled base or an error
     */
    public @NotNull BlueprintResponse<CompiledBase> compile(final @NotNull ConfigurationNode itemNode) {
        final BlueprintResponse<String> typeResponse = ConfigNodes.stringField(itemNode, "type", "material");
        if (!typeResponse.isSuccess()) {
            return typeResponse.propagate("");
        }

        final String type = typeResponse.value();
        final ItemBase base = this.find(type);
        if (base == null) {
            final BuiltinBase builtin = BuiltinBase.fromId(type);
            if (builtin != null) {
                return BlueprintResponse.error(
                        BlueprintResult.UNKNOWN_TYPE,
                        "type",
                        "Unknown item base '" + type + "'. Built-in base '" + builtin.id()
                                + "' is not registered; enable it with "
                                + BuiltinPreset.baseEnableHint(builtin) + "."
                );
            }
            return BlueprintResponse.error(BlueprintResult.UNKNOWN_TYPE, "type", "Unknown item base '" + type + "'.");
        }

        return base.compile(itemNode);
    }

    private static @NotNull String normalize(final @NotNull String id) {
        return Objects.requireNonNull(id, "id").trim().toLowerCase(Locale.ROOT);
    }

}
