package honzacode.semester_assignment.category.dto;

public record CategoryResponse(
        Long id,
        String name,
        String description,
        Long parentId,
        String parentName
) {
}
