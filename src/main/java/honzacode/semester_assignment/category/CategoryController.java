package honzacode.semester_assignment.category;

import honzacode.semester_assignment.category.dto.CategoryResponse;
import honzacode.semester_assignment.category.dto.CreateCategoryRequest;
import honzacode.semester_assignment.category.dto.UpdateCategoryRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import honzacode.semester_assignment.shared.web.PageableUtils;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Category hierarchy management.")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List categories with pagination and optional filtering.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category page returned."),
            @ApiResponse(responseCode = "400", description = "The filter or pagination parameters are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public PageResponse<CategoryResponse> findAll(
            @PageableDefault(size = 20, sort = "name") Pageable pageable,
            @Parameter(
                    description = "Filter expression using comparisons, parentheses, AND, and OR.",
                    example = "name ct 'coffee' AND parentId eq 1")
            @RequestParam(required = false) String filter) {
        return categoryService.findAll(PageableUtils.limitPageSize(pageable), filter);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a category by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category returned."),
            @ApiResponse(responseCode = "400", description = "The category ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "404", description = "Category not found.")
    })
    public CategoryResponse findById(@PathVariable Long id) {
        return categoryService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Create a category.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Category created."),
            @ApiResponse(responseCode = "400", description = "The request is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "The parent category was not found."),
            @ApiResponse(responseCode = "409", description = "A category with this name already exists.")
    })
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryResponse response = categoryService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Replace a category.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Category updated."),
            @ApiResponse(responseCode = "400", description = "The request or category ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Category or parent category not found."),
            @ApiResponse(responseCode = "409", description = "The category name conflicts with existing data.")
    })
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a category.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Category deleted."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Category not found."),
            @ApiResponse(responseCode = "409", description = "The category is still referenced.")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
