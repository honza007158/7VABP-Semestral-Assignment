package honzacode.semester_assignment.category;

import honzacode.semester_assignment.category.dto.UpdateCategoryRequest;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.filter.FilterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CategoryServiceTest {

    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final FilterService filterService = mock(FilterService.class);
    private CategoryServiceImpl categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryServiceImpl(categoryRepository, categoryMapper, filterService);
    }

    @Test
    void updateAllowsItsExistingNameAndTrimsIt() {
        Category category = category(1L, "Root");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Root", 1L)).thenReturn(false);

        categoryService.update(1L, new UpdateCategoryRequest(" Root ", null, null));

        assertEquals("Root", category.getName());
        verify(categoryRepository).existsByNameIgnoreCaseAndIdNot("Root", 1L);
    }

    @Test
    void updateRejectsParentWhenCategoryAppearsInItsAncestorChain() {
        Category root = category(1L, "Root");
        Category child = category(2L, "Child");
        Category grandchild = category(3L, "Grandchild");
        child.setParent(root);
        grandchild.setParent(child);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(root));
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(grandchild));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Root", 1L)).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> categoryService.update(1L, new UpdateCategoryRequest("Root", null, 3L)));
    }

    private Category category(long id, String name) {
        Category category = new Category();
        ReflectionTestUtils.setField(category, "id", id);
        category.setName(name);
        return category;
    }
}
