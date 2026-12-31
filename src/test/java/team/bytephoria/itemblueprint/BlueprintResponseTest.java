package team.bytephoria.itemblueprint;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintResponseTest {

    @Test
    void successExposesValueAndDefaults() {
        final Object value = new Object();
        final BlueprintResponse<Object> response = BlueprintResponse.success(value);

        assertTrue(response.isSuccess());
        assertSame(value, response.value());
        assertSame(value, response.orElseThrow());
        assertEquals("", response.path());
        assertEquals("", response.message());
    }

    @Test
    void errorExposesResultPathAndMessage() {
        final BlueprintResponse<String> response = BlueprintResponse.error(
                BlueprintResult.INVALID_VALUE,
                "amount",
                "must be positive"
        );

        assertFalse(response.isSuccess());
        assertNull(response.value());
        assertEquals(BlueprintResult.INVALID_VALUE, response.result());
        assertEquals("amount", response.path());
        assertEquals("must be positive", response.message());
        final IllegalStateException exception = assertThrows(IllegalStateException.class, response::orElseThrow);
        assertEquals("[amount] must be positive", exception.getMessage());
    }

    @Test
    void propagateKeepsPathWhenPrefixIsEmpty() {
        final BlueprintResponse<String> error = BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "material", "boom");

        final BlueprintResponse<Object> propagated = error.propagate("");

        assertEquals("material", propagated.path());
        assertEquals(BlueprintResult.INVALID_VALUE, propagated.result());
        assertEquals("boom", propagated.message());
    }

    @Test
    void propagateKeepsPrefixWhenPathIsEmpty() {
        final BlueprintResponse<String> error = BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "", "boom");

        final BlueprintResponse<Object> propagated = error.propagate("components");

        assertEquals("components", propagated.path());
    }

    @Test
    void propagateJoinsPrefixAndPath() {
        final BlueprintResponse<String> error = BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "level", "boom");

        final BlueprintResponse<Object> propagated = error.propagate("enchantments.[0]");

        assertEquals("enchantments.[0].level", propagated.path());
    }

    @Test
    void propagateDoesNotAddDotBeforeIndexedPath() {
        final BlueprintResponse<String> error = BlueprintResponse.error(BlueprintResult.INVALID_VALUE, "[0].id", "boom");

        final BlueprintResponse<Object> propagated = error.propagate("enchantments");

        assertEquals("enchantments[0].id", propagated.path());
    }

    @Test
    void propagateRejectsSuccess() {
        final BlueprintResponse<String> success = BlueprintResponse.success("value");

        assertThrows(IllegalStateException.class, () -> success.propagate("anything"));
    }

    @Test
    void factoriesRejectInvalidStates() {
        assertThrows(NullPointerException.class, () -> BlueprintResponse.success(null));
        assertThrows(IllegalArgumentException.class, () -> BlueprintResponse.error(BlueprintResult.SUCCESS, "a", "b"));
        assertThrows(IllegalArgumentException.class, () -> new BlueprintResponse.Response<>(BlueprintResult.SUCCESS, null, "", ""));
        assertThrows(IllegalArgumentException.class, () -> new BlueprintResponse.Response<>(BlueprintResult.INVALID_VALUE, "value", "", ""));
    }

}
