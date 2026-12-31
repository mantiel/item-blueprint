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

public final class ItemComponentRegistry {

    private final @NotNull Map<String, ItemComponent> components = new ConcurrentHashMap<>();

    public void clear() {
        this.components.clear();
    }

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

    public void unregister(final @NotNull String id) {
        this.components.remove(normalize(id));
    }

    public boolean isRegistered(final @NotNull String id) {
        return this.components.containsKey(normalize(id));
    }

    public @NotNull @Unmodifiable Set<String> registeredIds() {
        return Set.copyOf(this.components.keySet());
    }

    private @Nullable ItemComponent find(final @NotNull String id) {
        return this.components.get(normalize(id));
    }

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
