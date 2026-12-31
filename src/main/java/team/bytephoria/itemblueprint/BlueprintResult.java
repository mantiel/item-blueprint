package team.bytephoria.itemblueprint;

public enum BlueprintResult {

    SUCCESS,
    MISSING_FIELD,
    UNKNOWN_TYPE,
    INVALID_VALUE,
    INVALID_SHAPE;

    public boolean isSuccess() {
        return this == SUCCESS;
    }

}
