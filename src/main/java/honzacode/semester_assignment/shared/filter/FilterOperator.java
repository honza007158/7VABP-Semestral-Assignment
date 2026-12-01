package honzacode.semester_assignment.shared.filter;

import java.util.Arrays;

public enum FilterOperator {
    EQ("eq"),
    NE("ne"),
    GT("gt"),
    GE("ge"),
    LT("lt"),
    LE("le"),
    IN("in"),
    CT("ct"),
    SW("sw"),
    CV("cv");

    private final String code;

    FilterOperator(String code) {
        this.code = code;
    }

    static FilterOperator fromCode(String code) {
        return Arrays.stream(values())
                .filter(operator -> operator.code.equals(code))
                .findFirst()
                .orElse(null);
    }
}
