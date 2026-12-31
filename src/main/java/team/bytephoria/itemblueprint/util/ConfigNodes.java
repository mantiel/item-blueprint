package team.bytephoria.itemblueprint.util;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.Scalars;
import team.bytephoria.itemblueprint.BlueprintResponse;
import team.bytephoria.itemblueprint.BlueprintResult;
import team.bytephoria.itemblueprint.context.BlueprintContext;
import team.bytephoria.itemblueprint.text.TextSerializer;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Configurate node helpers with strict validation and path-aware errors.
 * <p>
 * Strict readers return the fallback only when the field is absent or {@code null}; wrong node
 * shapes and values that cannot be coerced produce an {@link BlueprintResult#INVALID_VALUE} error
 * whose path is the field name.
 */
public final class ConfigNodes {

    private static final Pattern HEX_COLOR = Pattern.compile("^#?[0-9a-fA-F]{6}$");

    private ConfigNodes() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Reads a required non-blank string field.
     *
     * @param node parent node
     * @param field field name
     * @return the value or a {@link BlueprintResult#MISSING_FIELD}/{@link BlueprintResult#INVALID_VALUE} error
     */
    public static @NotNull BlueprintResponse<String> requiredString(final @NotNull ConfigurationNode node, final @NotNull String field) {
        final ConfigurationNode child = node.node(field);
        if (isAbsent(child)) {
            return BlueprintResponse.error(BlueprintResult.MISSING_FIELD, field, "Missing required field '" + field + "'.");
        }

        if (child.isMap() || child.isList()) {
            return BlueprintResponse.error(BlueprintResult.INVALID_VALUE, field, "Field '" + field + "' must be a string.");
        }

        final String value = child.getString();
        if (value == null || value.isBlank()) {
            return BlueprintResponse.error(BlueprintResult.MISSING_FIELD, field, "Missing required field '" + field + "'.");
        }

        return BlueprintResponse.success(value);
    }

    /**
     * Reads an optional string field, returning the fallback only when the field is absent.
     *
     * @param node parent node
     * @param field field name
     * @param fallback value used when the field is absent
     * @return the value or an error
     */
    public static @NotNull BlueprintResponse<String> stringField(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final @NotNull String fallback
    ) {
        return scalarField(node, field, fallback, Scalars.STRING, "string");
    }

    /**
     * Reads an optional integer field, returning the fallback only when the field is absent.
     *
     * @param node parent node
     * @param field field name
     * @param fallback value used when the field is absent
     * @return the value or an error
     */
    public static @NotNull BlueprintResponse<Integer> intField(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final int fallback
    ) {
        return scalarField(node, field, fallback, Scalars.INTEGER, "integer");
    }

    /**
     * Reads an optional boolean field, returning the fallback only when the field is absent.
     *
     * @param node parent node
     * @param field field name
     * @param fallback value used when the field is absent
     * @return the value or an error
     */
    public static @NotNull BlueprintResponse<Boolean> booleanField(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final boolean fallback
    ) {
        final ConfigurationNode child = node.node(field);
        if (isAbsent(child)) {
            return BlueprintResponse.success(fallback);
        }

        if (child.isMap() || child.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    field,
                    "Field '" + field + "' must be a boolean."
            );
        }

        final Object raw = child.rawScalar();
        if (raw instanceof final Boolean bool) {
            return BlueprintResponse.success(bool);
        }

        if (raw instanceof final String text) {
            if (text.equalsIgnoreCase("true")) {
                return BlueprintResponse.success(true);
            }

            if (text.equalsIgnoreCase("false")) {
                return BlueprintResponse.success(false);
            }
        }

        return BlueprintResponse.error(
                BlueprintResult.INVALID_VALUE,
                field,
                "Field '" + field + "' must be a valid boolean."
        );
    }

    /**
     * Reads an optional floating-point field, returning the fallback only when the field is absent.
     *
     * @param node parent node
     * @param field field name
     * @param fallback value used when the field is absent
     * @return the value or an error
     */
    public static @NotNull BlueprintResponse<Double> doubleField(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final double fallback
    ) {
        return scalarField(node, field, fallback, Scalars.DOUBLE, "number");
    }

    private static <T> @NotNull BlueprintResponse<T> scalarField(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final @NotNull T fallback,
            final @NotNull ScalarSerializer<T> serializer,
            final @NotNull String typeName
    ) {
        final ConfigurationNode child = node.node(field);
        if (isAbsent(child)) {
            return BlueprintResponse.success(fallback);
        }

        if (child.isMap() || child.isList()) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    field,
                    "Field '" + field + "' must be a " + typeName + "."
            );
        }

        final T value = serializer.tryDeserialize(child.rawScalar());
        if (value == null) {
            return BlueprintResponse.error(
                    BlueprintResult.INVALID_VALUE,
                    field,
                    "Field '" + field + "' must be a valid " + typeName + "."
            );
        }

        return BlueprintResponse.success(value);
    }

    /**
     * Checks whether a node is virtual or explicitly {@code null}.
     *
     * @param node node to check
     * @return {@code true} when the node should be treated as absent
     */
    public static boolean isAbsent(final @NotNull ConfigurationNode node) {
        return node.virtual() || node.isNull();
    }

    /**
     * Reads a child string without validation.
     *
     * @param node parent node
     * @param field field name
     * @return the raw string, or {@code null}
     */
    public static @Nullable String string(final @NotNull ConfigurationNode node, final @NotNull String field) {
        return node.node(field).getString();
    }

    /**
     * Reads an optional string, silently using the fallback on invalid values.
     *
     * @param node parent node
     * @param field field name
     * @param fallback fallback value
     * @return the value or fallback
     * @deprecated silently returns the fallback when the value is invalid; use {@link #stringField}.
     */
    @Deprecated
    public static @NotNull String optionalString(
            final @NotNull ConfigurationNode node,
            final @NotNull String field,
            final @NotNull String fallback
    ) {
        return node.node(field).getString(fallback);
    }

    /**
     * Reads an optional integer, silently using the fallback on invalid values.
     *
     * @param node parent node
     * @param field field name
     * @param fallback fallback value
     * @return the value or fallback
     * @deprecated silently returns the fallback when the value is invalid; use {@link #intField}.
     */
    @Deprecated
    public static int optionalInt(final @NotNull ConfigurationNode node, final @NotNull String field, final int fallback) {
        return node.node(field).getInt(fallback);
    }

    /**
     * Reads an optional boolean, silently using the fallback on invalid values.
     *
     * @param node parent node
     * @param field field name
     * @param fallback fallback value
     * @return the value or fallback
     * @deprecated silently returns the fallback when the value is invalid; use {@link #booleanField}.
     */
    @Deprecated
    public static boolean optionalBoolean(final @NotNull ConfigurationNode node, final @NotNull String field, final boolean fallback) {
        return node.node(field).getBoolean(fallback);
    }

    /**
     * Converts a kebab-case or snake_case name into an enum constant.
     *
     * @param raw raw name
     * @param enumType enum type
     * @param <E> enum type
     * @return matching constant, or {@code null} when unknown or blank
     */
    public static @Nullable <E extends Enum<E>> E kebabToEnum(final @Nullable String raw, final @NotNull Class<E> enumType) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        final String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        try {
            return Enum.valueOf(enumType, normalized);
        } catch (final IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Resolves a material by name, accepting kebab-case and lowercase input.
     *
     * @param raw material name
     * @return the material, or {@code null} when unknown
     */
    public static @Nullable Material materialByName(final @Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        final String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        return Material.getMaterial(normalized, false);
    }

    /**
     * Resolves a registry entry by key, accepting both {@code key} and {@code namespace:key} and
     * normalizing kebab-case to snake_case.
     *
     * @param registry registry to query
     * @param raw raw key
     * @param <T> registry value type
     * @return the resolved entry, or {@code null} when unknown or invalid
     */
    public static <T extends Keyed> @Nullable T registryValue(final @NotNull Registry<T> registry, final @Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        final NamespacedKey key;
        try {
            key = NamespacedKey.fromString(raw.trim().toLowerCase(Locale.ROOT).replace('-', '_'));
        } catch (final IllegalArgumentException exception) {
            return null;
        }

        return key != null ? registry.get(key) : null;
    }

    /**
     * Parses a strict {@code #RRGGBB} or {@code RRGGBB} hex color.
     *
     * @param raw raw color string
     * @return the parsed color, or {@code null} when invalid
     */
    public static @Nullable Color parseHexColor(final @NotNull String raw) {
        final String trimmed = raw.trim();
        if (!HEX_COLOR.matcher(trimmed).matches()) {
            return null;
        }

        final String hex = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        return Color.fromRGB(Integer.parseInt(hex, 16));
    }

    /**
     * Resolves placeholders and serializes text into a component.
     *
     * @param raw raw text
     * @param context placeholder context
     * @param serializer text serializer
     * @return the serialized component
     */
    public static @NotNull Component resolveText(
            final @NotNull String raw,
            final @NotNull BlueprintContext context,
            final @NotNull TextSerializer serializer
    ) {
        return serializer.serialize(context.resolve(raw));
    }

    /**
     * Returns list children, or an empty list for non-list nodes.
     *
     * @param node node to inspect
     * @return children nodes
     */
    public static @NotNull List<? extends ConfigurationNode> childrenList(final @NotNull ConfigurationNode node) {
        return node.isList() ? node.childrenList() : List.of();
    }

    /**
     * Reads a list of strings leniently, using empty strings for missing values.
     *
     * @param node node to inspect
     * @return immutable list of strings
     */
    public static @NotNull @Unmodifiable List<String> stringList(final @NotNull ConfigurationNode node) {
        return childrenList(node).stream().map(child -> child.getString("")).toList();
    }

}
