package team.bytephoria.itemblueprint.component;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maps component ids (matched case-insensitively) to {@link ItemComponent} implementations.
 */
public final class ItemComponentRegistry {

    private final @NotNull Map<String, ItemComponent> components = new ConcurrentHashMap<>();

    /**
     * Creates an empty registry.
     */
    public ItemComponentRegistry() { }

    /**
     * Removes all registered components.
     */
    public void clear() {
        this.components.clear();
    }

    /**
     * Registers a component under the given id.
     *
     * @param id component id, case-insensitive
     * @param component component implementation
     * @throws IllegalArgumentException if the id is blank
     * @throws IllegalStateException if the id is already registered
     */
    public void register(final @NotNull String id, final @NotNull ItemComponent component) {
        final String key = normalize(id);
        if (key.isEmpty()) {
            throw new IllegalArgumentException("Item component id must not be blank.");
        }
        Objects.requireNonNull(component, "component");

        if (this.components.putIfAbsent(key, component) != null) {
            throw new IllegalStateException("Item component '" + key + "' is already registered.");
        }
    }

    /**
     * Removes a component registration.
     *
     * @param id component id
     */
    public void unregister(final @NotNull String id) {
        this.components.remove(normalize(id));
    }

    /**
     * Checks whether a component is registered under the given id.
     *
     * @param id component id
     * @return {@code true} if registered
     */
    public boolean isRegistered(final @NotNull String id) {
        return this.components.containsKey(normalize(id));
    }

    /**
     * Returns the registered component ids.
     *
     * @return an immutable snapshot of registered ids
     */
    public @NotNull @Unmodifiable Set<String> registeredIds() {
        return Set.copyOf(this.components.keySet());
    }

    private @Nullable ItemComponent find(final @NotNull String id) {
        return this.components.get(normalize(id));
    }

    /**
     * Compiles the component registered under the given id.
     *
     * @param id component id
     * @param node component value node
     * @return the compiled component or an error; unknown ids have an empty error path
     */
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull String id, final @NotNull ConfigurationNode node) {
        final ItemComponent component = this.find(id);
        if (component == null) {
            // The caller is responsible for prefixing the component id to the error path.
            return BlueprintResponse.error(BlueprintResult.UNKNOWN_TYPE, "", "Unknown item component '" + id + "'.");
        }

        return component.compile(node);
    }

    private static @NotNull String normalize(final @NotNull String id) {
        return Objects.requireNonNull(id, "id").trim().toLowerCase(Locale.ROOT);
    }

}
