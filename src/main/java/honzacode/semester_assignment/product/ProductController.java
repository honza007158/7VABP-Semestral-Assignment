package honzacode.semester_assignment.product;

import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.product.dto.ReplaceProductTagsRequest;
import honzacode.semester_assignment.product.dto.UpdateProductRequest;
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
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product catalog, inventory, and tags.")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "List products with pagination and optional filtering.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product page returned."),
            @ApiResponse(responseCode = "400", description = "The filter or pagination parameters are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public PageResponse<ProductResponse> findAll(
            @PageableDefault(size = 20, sort = "name") Pageable pageable,
            @Parameter(
                    description = "Filter with eq/ne/gt/ge/lt/le/in/ct/sw/cv. Supports parentheses, AND, and OR.",
                    example = "(price gt 100 OR tags cv 'sale') AND name ct 'shirt'")
            @RequestParam(required = false) String filter) {
        return productService.findAll(PageableUtils.limitPageSize(pageable), filter);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product returned."),
            @ApiResponse(responseCode = "400", description = "The product ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "404", description = "Product not found.")
    })
    public ProductResponse findById(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Create a product.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created."),
            @ApiResponse(responseCode = "400", description = "The request is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "The category was not found."),
            @ApiResponse(responseCode = "409", description = "The SKU is already in use.")
    })
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductResponse response = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Replace a product.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product updated."),
            @ApiResponse(responseCode = "400", description = "The request or product ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Product or category not found."),
            @ApiResponse(responseCode = "409", description = "The SKU conflicts or the product changed concurrently.")
    })
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    @PutMapping("/{id}/tags")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Replace all tags for a product.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product tags replaced."),
            @ApiResponse(responseCode = "400", description = "The request or product ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "MANAGER or ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Product not found."),
            @ApiResponse(responseCode = "409", description = "The product changed concurrently.")
    })
    public ProductResponse replaceTags(
            @PathVariable Long id,
            @Valid @RequestBody ReplaceProductTagsRequest request) {
        return productService.replaceTags(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Deactivate a product.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product deactivated."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Product not found.")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
