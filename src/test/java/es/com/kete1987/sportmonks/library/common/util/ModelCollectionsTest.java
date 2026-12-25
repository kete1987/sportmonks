package es.com.kete1987.sportmonks.library.common.util;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ModelCollectionsTest {

    @Test
    void unmodifiable_returnsNullWhenListIsNull() {
        assertNull(ModelCollections.unmodifiable(null));
    }

    @Test
    void unmodifiable_returnsUnmodifiableViewWhenListIsNonNull() {
        List<String> source = Arrays.asList("a", "b", "c");

        List<String> result = ModelCollections.unmodifiable(source);

        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("a", result.get(0));
        assertThrows(UnsupportedOperationException.class, () -> result.add("d"),
                "Result should be unmodifiable");
    }

    @Test
    void unmodifiable_emptyListReturnsEmptyUnmodifiableView() {
        List<String> result = ModelCollections.unmodifiable(List.of());

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void unmodifiableMap_returnsNullWhenMapIsNull() {
        assertNull(ModelCollections.unmodifiableMap(null));
    }

    @Test
    void unmodifiableMap_returnsUnmodifiableViewWhenMapIsNonNull() {
        Map<Integer, String> source = new HashMap<>();
        source.put(1, "a");

        Map<Integer, String> result = ModelCollections.unmodifiableMap(source);

        assertEquals(source, result);
        assertThrows(UnsupportedOperationException.class, () -> result.put(2, "b"));
    }
}
