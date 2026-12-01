package honzacode.semester_assignment.shared.filter;

import java.util.Set;

public record FilterField(
        String entityPath,
        Class<?> valueType,
        boolean collection,
        Set<FilterOperator> operators
) {

    private static final Set<FilterOperator> TEXT_OPERATORS = Set.of(
            FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN,
            FilterOperator.CT, FilterOperator.SW);
    private static final Set<FilterOperator> COMPARABLE_OPERATORS = Set.of(
            FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN,
            FilterOperator.GT, FilterOperator.GE, FilterOperator.LT, FilterOperator.LE);
    private static final Set<FilterOperator> EQUALITY_OPERATORS = Set.of(
            FilterOperator.EQ, FilterOperator.NE, FilterOperator.IN);

    public FilterField {
        operators = Set.copyOf(operators);
    }

    public static FilterField text(String entityPath) {
        return new FilterField(entityPath, String.class, false, TEXT_OPERATORS);
    }

    public static FilterField number(String entityPath, Class<?> valueType) {
        return new FilterField(entityPath, valueType, false, COMPARABLE_OPERATORS);
    }

    public static FilterField date(String entityPath, Class<?> valueType) {
        return new FilterField(entityPath, valueType, false, COMPARABLE_OPERATORS);
    }

    public static FilterField bool(String entityPath) {
        return new FilterField(entityPath, Boolean.class, false, EQUALITY_OPERATORS);
    }

    public static FilterField enumeration(String entityPath, Class<?> enumType) {
        return new FilterField(entityPath, enumType, false, EQUALITY_OPERATORS);
    }

    public static FilterField stringCollection(String entityPath) {
        return new FilterField(entityPath, String.class, true, Set.of(FilterOperator.CV));
    }
}
