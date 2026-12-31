package team.bytephoria.itemblueprint.text;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A bounded, thread-safe decorator that caches the components produced by another
 * {@link TextSerializer}. Useful for dynamic texts that repeat often (for example menu text with
 * placeholders resolved to the same values on every refresh) and whose delegate parsing is
 * expensive.
 * <p>
 * The cache uses access-order eviction and never grows beyond {@code maxEntries}. Only use this
 * decorator when repeated texts are expected; unique texts mostly add cache overhead and memory
 * retention. The same decorator instance must be reused across builds to get hits.
 */
public final class CachingTextSerializer implements TextSerializer {

    private final @NotNull TextSerializer delegate;
    private final int maxEntries;
    private final @NotNull Map<String, Component> cache;

    /**
     * Creates a caching serializer.
     *
     * @param delegate serializer invoked on cache misses
     * @param maxEntries maximum number of cached entries, must be at least {@code 1}
     * @throws IllegalArgumentException if {@code maxEntries} is less than {@code 1}
     */
    public CachingTextSerializer(final @NotNull TextSerializer delegate, final int maxEntries) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        if (maxEntries < 1) {
            throw new IllegalArgumentException("maxEntries must be at least 1 (got " + maxEntries + ").");
        }

        this.maxEntries = maxEntries;
        this.cache = new LinkedHashMap<>(Math.min(maxEntries, 64), 0.75f, true);
    }

    @Override
    public @NotNull Component serialize(final @NotNull String raw) {
        Objects.requireNonNull(raw, "raw");

        synchronized (this.cache) {
            final Component cached = this.cache.get(raw);
            if (cached != null) {
                return cached;
            }
        }

        final Component serialized = this.delegate.serialize(raw);
        synchronized (this.cache) {
            this.cache.put(raw, serialized);
            if (this.cache.size() > this.maxEntries) {
                final Iterator<Map.Entry<String, Component>> iterator = this.cache.entrySet().iterator();
                if (iterator.hasNext()) {
                    iterator.next();
                    iterator.remove();
                }
            }
        }
        return serialized;
    }

    /**
     * Returns the maximum number of cached entries.
     *
     * @return the cache capacity
     */
    public int maxEntries() {
        return this.maxEntries;
    }

    /**
     * Returns the current number of cached entries.
     *
     * @return current cache size
     */
    public int size() {
        synchronized (this.cache) {
            return this.cache.size();
        }
    }

    /**
     * Removes all cached entries.
     */
    public void clear() {
        synchronized (this.cache) {
            this.cache.clear();
        }
    }

}
