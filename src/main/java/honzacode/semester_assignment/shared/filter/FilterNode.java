package honzacode.semester_assignment.shared.filter;

public sealed interface FilterNode permits ComparisonNode, AndNode, OrNode {
}
