package at.grundwasser.well;

/**
 * Neutral exception carrying only an error code and optional field name,
 * never raw profile values, paths, or coordinates.
 */
public final class WellException extends IllegalArgumentException {
    private final String code;
    private final String field;

    public WellException(String code) {
        this(code, null);
    }

    public WellException(String code, String field) {
        super(field == null || field.isBlank() ? code : code + ":" + field);
        this.code = code;
        this.field = field;
    }

    public String code() {
        return code;
    }

    public String field() {
        return field;
    }
}
