package team.bytephoria.itemblueprint.text;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CachingTextSerializerTest {

    @Test
    void cachesRepeatedSerializations() {
        final AtomicInteger calls = new AtomicInteger();
        final TextSerializer delegate = raw -> {
            calls.incrementAndGet();
            return Component.text(raw);
        };
        final CachingTextSerializer serializer = new CachingTextSerializer(delegate, 2);

        assertEquals(Component.text("hello"), serializer.serialize("hello"));
        assertEquals(Component.text("hello"), serializer.serialize("hello"));
        assertEquals(1, calls.get());
        assertEquals(1, serializer.size());
    }

    @Test
    void evictsLeastRecentlyUsedEntries() {
        final AtomicInteger calls = new AtomicInteger();
        final TextSerializer delegate = raw -> {
            calls.incrementAndGet();
            return Component.text(raw);
        };
        final CachingTextSerializer serializer = new CachingTextSerializer(delegate, 2);

        serializer.serialize("a");
        serializer.serialize("b");
        serializer.serialize("a");
        serializer.serialize("c");

        assertEquals(2, serializer.maxEntries());
        assertEquals(2, serializer.size());
        assertEquals(3, calls.get());

        serializer.serialize("a");
        assertEquals(3, calls.get());
        serializer.serialize("b");
        assertEquals(4, calls.get());
    }

    @Test
    void clearRemovesEntriesAndRejectsInvalidCapacity() {
        final CachingTextSerializer serializer = new CachingTextSerializer(TextSerializers.plain(), 1);
        serializer.serialize("value");
        assertEquals(1, serializer.size());
        serializer.clear();
        assertEquals(0, serializer.size());

        assertThrows(IllegalArgumentException.class, () -> new CachingTextSerializer(TextSerializers.plain(), 0));
        assertThrows(IllegalArgumentException.class, () -> new CachingTextSerializer(TextSerializers.plain(), -5));
        assertThrows(NullPointerException.class, () -> new CachingTextSerializer(null, 1));
    }

}
