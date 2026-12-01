package honzacode.semester_assignment.category;

import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.category.dto.UpdateCategoryRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CategoryService {

    PageResponse<CategoryResponse> findAll(Pageable pageable, String filter);

    default PageResponse<CategoryResponse> findAll(Pageable pageable) {
        return findAll(pageable, null);
    }

    CategoryResponse findById(Long id);

    CategoryResponse create(CreateCategoryRequest request);

    CategoryResponse update(Long id, UpdateCategoryRequest request);

    void delete(Long id);
}
