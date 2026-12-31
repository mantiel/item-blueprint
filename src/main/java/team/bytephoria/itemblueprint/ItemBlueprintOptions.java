package team.bytephoria.itemblueprint;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import team.bytephoria.itemblueprint.text.TextSerializer;
import team.bytephoria.itemblueprint.text.TextSerializers;

import java.util.Objects;
import java.util.regex.Pattern;

public final class ItemBlueprintOptions {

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

    @Contract(" -> new")
    public static @NotNull ItemBlueprintOptions defaults() {
        return builder().build();
    }

    @Contract(" -> new")
    public static @NotNull Builder builder() {
        return new Builder();
    }

    public @NotNull TextSerializer textSerializer() {
        return this.textSerializer;
    }

    public @NotNull String namespace() {
        return this.namespace;
    }

    public boolean strictComponents() {
        return this.strictComponents;
    }

    public static final class Builder {

        private @NotNull TextSerializer textSerializer = TextSerializers.miniMessage();
        private @NotNull String namespace = DEFAULT_NAMESPACE;
        private boolean strictComponents = true;

        private Builder() { }

        public @NotNull Builder textSerializer(final @NotNull TextSerializer textSerializer) {
            this.textSerializer = Objects.requireNonNull(textSerializer, "textSerializer");
            return this;
        }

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

        public @NotNull Builder strictComponents(final boolean strictComponents) {
            this.strictComponents = strictComponents;
            return this;
        }

        public @NotNull Builder lenientComponents() {
            this.strictComponents = false;
            return this;
        }

        @Contract(" -> new")
        public @NotNull ItemBlueprintOptions build() {
            return new ItemBlueprintOptions(this);
        }

    }

}
