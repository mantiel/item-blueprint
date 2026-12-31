package team.bytephoria.itemblueprint.component.builtin;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.ItemBlueprintOptions;
import team.bytephoria.itemblueprint.component.CompiledComponent;
import team.bytephoria.itemblueprint.component.CompiledMetaComponent;
import team.bytephoria.itemblueprint.component.ItemComponent;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.util.ConfigNodes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Stores scalar values as strings in the item's persistent data container. Keys without a
 * namespace use the configured namespace; explicit {@code namespace:key} entries are supported.
 */
public final class CustomDataComponent implements ItemComponent {

    private final @NotNull String namespace;

    /**
     * Creates a component that stores keys in the default namespace.
     */
    public CustomDataComponent() {
        this(ItemBlueprintOptions.DEFAULT_NAMESPACE);
    }

    /**
     * Creates a component that stores keys in the given namespace.
     *
     * @param namespace key namespace
     */
    public CustomDataComponent(final @NotNull String namespace) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        if (NamespacedKey.fromString(namespace + ":probe") == null) {
            throw new IllegalArgumentException("Invalid namespace '" + namespace + "'.");
        }
    }

    @Override
    public @NotNull BlueprintResponse<CompiledComponent> compile(final @NotNull ConfigurationNode configurationNode) {
        if (ConfigNodes.isAbsent(configurationNode)) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }
        if (!configurationNode.isMap()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_SHAPE,
                    "",
                    "The custom-data component must be a map of keys to scalar values."
            );
        }

        final Map<NamespacedKey, String> values = new LinkedHashMap<>();
        for (final Map.Entry<Object, ? extends ConfigurationNode> entry : configurationNode.childrenMap().entrySet()) {
            final String rawKey = String.valueOf(entry.getKey());
            final NamespacedKey key = this.parseKey(rawKey);
            if (key == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        rawKey,
                        "Invalid custom-data key '" + rawKey + "'. Keys must be lowercase and may only contain letters, digits, '.', '_' and '-'."
                );
            }
            if (values.containsKey(key)) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        rawKey,
                        "Duplicate custom-data key '" + rawKey + "'."
                );
            }

            final ConfigurationNode valueNode = entry.getValue();
            if (ConfigNodes.isAbsent(valueNode)) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        rawKey,
                        "Custom-data key '" + rawKey + "' must have a scalar value."
                );
            }
            if (valueNode.isMap() || valueNode.isList()) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        rawKey,
                        "Value for custom-data key '" + rawKey + "' must be a scalar."
                );
            }

            final String rawValue = valueNode.getString();
            if (rawValue == null) {
                return BlueprintResponse.error(
                        BlueprintResult.INVALID_VALUE,
                        rawKey,
                        "Custom-data key '" + rawKey + "' must have a scalar value."
                );
            }
            values.put(key, rawValue);
        }

        if (values.isEmpty()) {
            return BlueprintResponse.success((itemStack, context) -> { });
        }

        final Map<NamespacedKey, String> finalValues = Map.copyOf(values);
        return BlueprintResponse.success(new CompiledMetaComponent() {
            @Override
            public boolean applyMeta(
                    final @NotNull ItemStack itemStack,
                    final @NotNull ItemMeta meta,
                    final @NotNull BlueprintContext context
            ) {
                final PersistentDataContainer container = meta.getPersistentDataContainer();
                for (final Map.Entry<NamespacedKey, String> entry : finalValues.entrySet()) {
                    container.set(
                            entry.getKey(),
                            PersistentDataType.STRING,
                            context.resolve(entry.getValue())
                    );
                }
                return true;
            }
        });
    }

    private @Nullable NamespacedKey parseKey(final @NotNull String rawKey) {
        final String trimmed = rawKey.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        try {
            if (trimmed.indexOf(':') < 0) {
                return new NamespacedKey(this.namespace, trimmed);
            }
            return NamespacedKey.fromString(trimmed);
        } catch (final IllegalArgumentException exception) {
            return null;
        }
    }
}
