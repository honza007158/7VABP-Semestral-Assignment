package honzacode.semester_assignment.category;

import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.category.dto.UpdateCategoryRequest;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FieldRegistry;
import honzacode.semester_assignment.shared.filter.FilterField;
import honzacode.semester_assignment.shared.filter.FilterService;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
class CategoryServiceImpl implements CategoryService {

    private static final FieldRegistry<Category> FILTER_FIELDS = new FieldRegistry<>(Map.of(
            "id", FilterField.number("id", Long.class),
            "name", FilterField.text("name"),
            "description", FilterField.text("description"),
            "parentId", FilterField.number("parent.id", Long.class)));

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final FilterService filterService;

    CategoryServiceImpl(
            CategoryRepository categoryRepository,
            CategoryMapper categoryMapper,
            FilterService filterService) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
        this.filterService = filterService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CategoryResponse> findAll(Pageable pageable, String filter) {
        return PageResponse.from(categoryRepository.findAll(
                filterService.specification(filter, FILTER_FIELDS), pageable).map(categoryMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return categoryMapper.toResponse(getCategory(id));
    }

    @Override
    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String name = normalizeName(request.name());
        ensureNameIsAvailable(name, null);
        Category category = categoryMapper.toEntity(request);
        category.setName(name);
        category.setParent(resolveParent(request.parentId()));
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest request) {
        Category category = getCategory(id);
        String name = normalizeName(request.name());
        ensureNameIsAvailable(name, id);
        Category parent = resolveParent(request.parentId());
        ensureParentDoesNotCreateCycle(id, parent);
        categoryMapper.updateEntity(request, category);
        category.setName(name);
        category.setParent(parent);
        return categoryMapper.toResponse(category);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Category category = getCategory(id);
        if (categoryRepository.existsByParentId(id)) {
            throw new ConflictException("Category has child categories and cannot be deleted.");
        }
        categoryRepository.delete(category);
        categoryRepository.flush();
    }

    private Category getCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " was not found."));
    }

    private Category resolveParent(Long parentId) {
        if (parentId == null) {
            return null;
        }
        return getCategory(parentId);
    }

    private void ensureParentDoesNotCreateCycle(Long categoryId, Category parent) {
        Category ancestor = parent;
        while (ancestor != null) {
            if (categoryId.equals(ancestor.getId())) {
                throw new BadRequestException("A category cannot be its own ancestor.");
            }
            ancestor = ancestor.getParent();
        }
    }

    private void ensureNameIsAvailable(String name, Long currentId) {
        boolean alreadyExists = currentId == null
                ? categoryRepository.existsByNameIgnoreCase(name)
                : categoryRepository.existsByNameIgnoreCaseAndIdNot(name, currentId);
        if (alreadyExists) {
            throw new ConflictException("A category with this name already exists.");
        }
    }

    private String normalizeName(String name) {
        return name.trim();
    }
}
