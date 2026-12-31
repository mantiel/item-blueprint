package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.text.TextSerializers;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable configuration for {@link ItemBlueprintRegistry}: text serializer, namespace used for
 * generated registry keys (attributes, custom data) and handling of unknown components.
 */
public final class ItemBlueprintOptions {

    /** Default namespace for generated keys. */
    public static final @NotNull String DEFAULT_NAMESPACE = "item-blueprint";

    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("^[a-z0-9._-]+$");

    private final @NotNull TextSerializer textSerializer;
    private final @NotNull String namespace;
    private final boolean strictComponents;

    private ItemBlueprintOptions(final @NotNull Builder builder) {
        this.textSerializer = builder.textSerializer;
        this.namespace = builder.namespace;
        this.strictComponents = builder.strictComponents;
    }

    /**
     * Returns the default options: MiniMessage text, default namespace and strict components.
     *
     * @return default options
     */
    @Contract(" -> new")
    public static @NotNull ItemBlueprintOptions defaults() {
        return builder().build();
    }

    /**
     * Creates a new option's builder.
     *
     * @return a new builder
     */
    @Contract(" -> new")
    public static @NotNull Builder builder() {
        return new Builder();
    }

    /**
     * Returns the serializer used for item names and lore.
     *
     * @return the text serializer
     */
    public @NotNull TextSerializer textSerializer() {
        return this.textSerializer;
    }

    /**
     * Returns the namespace used for generated keys.
     *
     * @return the namespace
     */
    public @NotNull String namespace() {
        return this.namespace;
    }

    /**
     * Returns whether unknown component ids fail compilation instead of being skipped.
     *
     * @return {@code true} when unknown components are errors
     */
    public boolean strictComponents() {
        return this.strictComponents;
    }

    /**
     * Mutable builder for {@link ItemBlueprintOptions}.
     */
    public static final class Builder {

        private @NotNull TextSerializer textSerializer = TextSerializers.miniMessage();
        private @NotNull String namespace = DEFAULT_NAMESPACE;
        private boolean strictComponents = true;

        private Builder() { }

        /**
         * Sets the serializer used for names and lore.
         *
         * @param textSerializer text serializer
         * @return this builder
         */
        public @NotNull Builder textSerializer(final @NotNull TextSerializer textSerializer) {
            this.textSerializer = Objects.requireNonNull(textSerializer, "textSerializer");
            return this;
        }

        /**
         * Sets the namespace used for generated keys.
         *
         * @param namespace lowercase namespace matching {@code [a-z0-9._-]+}
         * @return this builder
         * @throws IllegalArgumentException if the namespace is invalid
         */
        public @NotNull Builder namespace(final @NotNull String namespace) {
            final String value = Objects.requireNonNull(namespace, "namespace");
            if (!NAMESPACE_PATTERN.matcher(value).matches()) {
                throw new IllegalArgumentException(
                        "Invalid namespace '" + namespace + "': only lowercase letters, digits, '.', '_' and '-' are allowed."
                );
            }

            this.namespace = value;
            return this;
        }

        /**
         * Sets whether unknown component ids fail compilation.
         *
         * @param strictComponents {@code true} to report unknown components as errors
         * @return this builder
         */
        public @NotNull Builder strictComponents(final boolean strictComponents) {
            this.strictComponents = strictComponents;
            return this;
        }

        /**
         * Configures the registry to log and skip unknown component ids instead of failing.
         *
         * @return this builder
         */
        public @NotNull Builder lenientComponents() {
            this.strictComponents = false;
            return this;
        }

        /**
         * Builds immutable options.
         *
         * @return the built options
         */
        @Contract(" -> new")
        public @NotNull ItemBlueprintOptions build() {
            return new ItemBlueprintOptions(this);
        }

    }

}
