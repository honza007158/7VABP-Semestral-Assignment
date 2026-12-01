package honzacode.semester_assignment.shared.filter;

import java.util.List;

public record ComparisonNode(
        String field,
        FilterOperator operator,
        List<FilterValue> values,
        int position
) implements FilterNode {

    public ComparisonNode {
        values = List.copyOf(values);
    }
}
