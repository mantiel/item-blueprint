package team.bytephoria.itemblueprint;

/**
 * Outcome of a blueprint parse, build or validation step.
 */
public enum BlueprintResult {

    /** The operation succeeded. */
    SUCCESS,

    /** A required field is missing or blank. */
    MISSING_FIELD,

    /** A base type, component id or registry key is not known. */
    UNKNOWN_TYPE,

    /** A value has the wrong type, format or range. */
    INVALID_VALUE,

    /** A node has the wrong shape (for example a scalar where a map or list is required). */
    INVALID_SHAPE;

    /**
     * Returns whether this result represents success.
     *
     * @return {@code true} only for {@link #SUCCESS}
     */
    public boolean isSuccess() {
        return this == SUCCESS;
    }

}
