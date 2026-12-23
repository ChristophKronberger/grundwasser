package at.grundwasser;

/**
 * Neutral exception carrying only an error code and optional field name,
 * never raw profile values, paths, or coordinates.
 */
final class WellException extends IllegalArgumentException {
    private final String code;
    private final String field;

    WellException(String code) {
        this(code, null);
    }

    WellException(String code, String field) {
        super(field == null || field.isBlank() ? code : code + ":" + field);
        this.code = code;
        this.field = field;
    }

    String code() {
        return code;
    }

    String field() {
        return field;
    }
}
