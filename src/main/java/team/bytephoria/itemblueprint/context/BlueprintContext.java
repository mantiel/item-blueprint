package team.bytephoria.itemblueprint.context;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immutable map of placeholder values substituted into blueprint text at build time.
 * <p>
 * Placeholders use the {@code {key}} syntax with lowercase keys containing letters, digits,
 * {@code _} or {@code -}. Unknown placeholders are left untouched.
 */
public final class BlueprintContext {

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{([a-z0-9_-]+)}");
    private static final BlueprintContext EMPTY = new BlueprintContext(Map.of());

    private final @NotNull Map<String, String> placeholders;

    private BlueprintContext(final @NotNull Map<String, String> placeholders) {
        this.placeholders = placeholders;
    }

    /**
     * Returns an empty context that leaves every text unchanged.
     *
     * @return the shared empty context
     */
    public static @NotNull BlueprintContext empty() {
        return EMPTY;
    }

    /**
     * Creates a builder for a new context.
     *
     * @return a new builder
     */
    @Contract(" -> new")
    public static @NotNull Builder builder() {
        return new Builder();
    }

    /**
     * Fast check for whether text may contain placeholders.
     *
     * @param raw raw text
     * @return {@code true} if the text contains an opening brace
     */
    public static boolean hasPlaceholders(final @NotNull String raw) {
        return raw.indexOf('{') >= 0;
    }

    /**
     * Replaces known placeholders in {@code raw}. Replacement values are not re-resolved.
     *
     * @param raw raw text
     * @return text with known placeholders replaced
     */
    public @NotNull String resolve(final @NotNull String raw) {
        if (this.placeholders.isEmpty() || raw.indexOf('{') < 0) {
            return raw;
        }

        final Matcher matcher = PLACEHOLDER_PATTERN.matcher(raw);
        final StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            final String replacement = this.placeholders.get(matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement != null ? replacement : matcher.group()));
        }

        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Builder for {@link BlueprintContext}.
     */
    public static final class Builder {

        private final @NotNull Map<String, String> placeholders = new HashMap<>();

        private Builder() { }

        /**
         * Adds a single placeholder.
         *
         * @param key placeholder key, referenced as {@code {key}}
         * @param value replacement value
         * @return this builder
         */
        public @NotNull Builder placeholder(final @NotNull String key, final @NotNull String value) {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
            this.placeholders.put(key, value);
            return this;
        }

        /**
         * Adds all entries of the given map as placeholders.
         *
         * @param values placeholder map
         * @return this builder
         */
        public @NotNull Builder placeholders(final @NotNull Map<String, String> values) {
            Objects.requireNonNull(values, "values");
            this.placeholders.putAll(values);
            return this;
        }

        /**
         * Builds an immutable context snapshot.
         *
         * @return the built context
         */
        @Contract(" -> new")
        public @NotNull BlueprintContext build() {
            return this.placeholders.isEmpty()
                    ? EMPTY
                    : new BlueprintContext(Map.copyOf(this.placeholders));
        }

    }

}
