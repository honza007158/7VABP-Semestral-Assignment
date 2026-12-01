package honzacode.semester_assignment.shared.filter;

public record FilterValue(Kind kind, String value, int position) {

    public enum Kind {
        STRING,
        NUMBER,
        BOOLEAN,
        BAREWORD
    }
}
