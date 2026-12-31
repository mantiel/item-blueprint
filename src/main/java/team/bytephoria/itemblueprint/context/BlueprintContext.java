package team.bytephoria.itemblueprint.context;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable map of placeholder values substituted into blueprint text at build time.
 * <p>
 * Placeholders use the {@code {key}} syntax with lowercase keys containing letters, digits,
 * {@code _} or {@code -}. Unknown placeholders and malformed braces are left untouched.
 */
public final class BlueprintContext {

    private static final String[] EMPTY_KEYS = new String[0];
    private static final String[] EMPTY_VALUES = new String[0];
    private static final BlueprintContext EMPTY = new BlueprintContext(Map.of());

    private final String[] keys;
    private final String[] values;
    private final int mask;
    private final boolean empty;

    private BlueprintContext(final @NotNull Map<String, String> placeholders) {
        int validCount = 0;
        for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
            Objects.requireNonNull(entry.getKey(), "key");
            Objects.requireNonNull(entry.getValue(), "value");
            if (isValidKey(entry.getKey())) {
                validCount++;
            }
        }

        if (validCount == 0) {
            this.empty = true;
            this.keys = EMPTY_KEYS;
            this.values = EMPTY_VALUES;
            this.mask = 0;
            return;
        }

        this.empty = false;
        final int capacity = Integer.highestOneBit(Math.max(1, validCount) * 4 - 1) << 1;
        this.keys = new String[capacity];
        this.values = new String[capacity];
        this.mask = capacity - 1;

        for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
            final String key = entry.getKey();
            if (!isValidKey(key)) {
                continue;
            }

            final String value = Objects.requireNonNull(entry.getValue(), "value");
            int slot = spread(key.hashCode()) & this.mask;
            while (this.keys[slot] != null) {
                slot = (slot + 1) & this.mask;
            }

            this.keys[slot] = key;
            this.values[slot] = value;
        }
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
     * Creates a context containing a single placeholder.
     *
     * @param key placeholder key without braces
     * @param value replacement value
     * @return a new context with the given placeholder
     */
    public static @NotNull BlueprintContext of(final @NotNull String key, final @NotNull String value) {
        return builder().placeholder(key, value).build();
    }

    /**
     * Creates a context from alternating key/value pairs.
     * <p>
     * Arguments are read in {@code key, value, key, value...} order. If the array has an odd
     * length, the trailing key is ignored.
     *
     * @param placeholders alternating placeholder keys and values
     * @return a new context containing the provided placeholders
     */
    public static @NotNull BlueprintContext of(final @NotNull String... placeholders) {
        return builder().placeholders(placeholders).build();
    }

    /**
     * Creates a context from a placeholder map.
     *
     * @param placeholders placeholder keys and values
     * @return a new context containing the provided placeholders
     */
    public static @NotNull BlueprintContext of(final @NotNull Map<String, String> placeholders) {
        return builder().placeholders(placeholders).build();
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
     * Returns {@code true} if the string contains a syntactically valid placeholder token.
     * <p>
     * A valid token uses the same key format accepted by {@link #resolve(String)}:
     * {@code {[a-z0-9_-]+}}. Malformed or unclosed braces are ignored.
     *
     * @param raw input text
     * @return whether a valid placeholder token is present
     */
    public static boolean hasPlaceholders(final @NotNull String raw) {
        final int length = raw.length();
        int open = raw.indexOf('{');
        while (open >= 0) {
            final int start = open + 1;
            int end = start;
            while (end < length && isValidKeyChar(raw.charAt(end))) {
                end++;
            }

            if (end == length) {
                return false;
            }

            if (end > start && raw.charAt(end) == '}') {
                return true;
            }

            open = raw.indexOf('{', end);
        }

        return false;
    }

    private static int spread(final int hash) {
        return hash ^ (hash >>> 16);
    }

    private static boolean isValidKey(final @NotNull String key) {
        if (key.isEmpty()) {
            return false;
        }

        for (int index = 0; index < key.length(); index++) {
            if (!isValidKeyChar(key.charAt(index))) {
                return false;
            }
        }

        return true;
    }

    private static boolean isValidKeyChar(final char current) {
        return (current >= 'a' && current <= 'z')
                || (current >= '0' && current <= '9')
                || current == '_'
                || current == '-';
    }

    /**
     * Replaces known placeholders in {@code raw}. Replacement values are not re-resolved.
     * <p>
     * Resolution scans the string once using a precomputed hash table and only allocates a
     * {@link StringBuilder} when at least one replacement is made; unknown tokens and
     * unclosed braces are left untouched.
     *
     * @param raw raw text
     * @return text with known placeholders replaced, or {@code raw} itself when unchanged
     */
    public @NotNull String resolve(final @NotNull String raw) {
        if (this.empty) {
            return raw;
        }

        int open = raw.indexOf('{');
        if (open < 0) {
            return raw;
        }

        final int length = raw.length();
        StringBuilder output = null;
        int copied = 0;

        do {
            int hash = 0;
            int end = open + 1;

            for (; end < length; end++) {
                final char current = raw.charAt(end);
                if (current == '}') {
                    break;
                }
                if (current == '{') {
                    open = end;
                    hash = 0;
                } else {
                    hash = 31 * hash + current;
                }
            }

            if (end >= length) {
                break;
            }

            final String value = this.find(raw, open + 1, end - open - 1, hash);
            if (value != null) {
                if (output == null) {
                    output = new StringBuilder(length + 32);
                }

                output.append(raw, copied, open).append(value);
                copied = end + 1;
            }

            open = raw.indexOf('{', end + 1);
        } while (open >= 0);

        return output == null ? raw : output.append(raw, copied, length).toString();
    }

    private @Nullable String find(final String raw, final int from, final int length, final int hash) {
        int slot = spread(hash) & this.mask;
        for (String key; (key = this.keys[slot]) != null; slot = (slot + 1) & this.mask) {
            if (key.length() == length && raw.regionMatches(from, key, 0, length)) {
                return this.values[slot];
            }
        }

        return null;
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
         * Adds a single integer placeholder.
         *
         * @param key placeholder key, referenced as {@code {key}}
         * @param value replacement value
         * @return this builder
         */
        public @NotNull Builder placeholder(final @NotNull String key, final int value) {
            return this.placeholder(key, Integer.toString(value));
        }

        /**
         * Adds alternating key/value placeholder pairs.
         * <p>
         * Arguments are read in {@code key, value, key, value...} order. If the array has an odd
         * length, the trailing key is ignored.
         *
         * @param placeholders alternating placeholder keys and values
         * @return this builder
         */
        public @NotNull Builder placeholders(final @NotNull String... placeholders) {
            Objects.requireNonNull(placeholders, "placeholders");
            for (int index = 0; index + 1 < placeholders.length; index += 2) {
                this.placeholder(placeholders[index], placeholders[index + 1]);
            }

            return this;
        }

        /**
         * Adds alternating key/value placeholder pairs from a list.
         *
         * @param placeholders alternating placeholder keys and values
         * @return this builder
         */
        public @NotNull Builder placeholders(final @NotNull List<String> placeholders) {
            Objects.requireNonNull(placeholders, "placeholders");
            return this.placeholders(placeholders.toArray(String[]::new));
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
                    : new BlueprintContext(this.placeholders);
        }

    }

}
