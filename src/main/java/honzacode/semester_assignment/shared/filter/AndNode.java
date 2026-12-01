package honzacode.semester_assignment.shared.filter;

public record AndNode(FilterNode left, FilterNode right) implements FilterNode {
}
