package honzacode.semester_assignment.product;

import honzacode.semester_assignment.category.Category;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.product.dto.ReplaceProductTagsRequest;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FilterService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ProductMapper productMapper = mock(ProductMapper.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final FilterService filterService = mock(FilterService.class);
    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(
                productRepository, productMapper, categoryService, entityManager, filterService);
    }

    @Test
    void createNormalizesSkuAndNameAndAssociatesExistingCategory() {
        CreateProductRequest request = new CreateProductRequest(
                " sku-42 ", "  Coffee beans  ", null, new BigDecimal("12.50"), 4, 9L);
        Product product = new Product();
        Category category = mock(Category.class);
        when(productRepository.existsBySkuIgnoreCase("SKU-42")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(product);
        when(entityManager.getReference(Category.class, 9L)).thenReturn(category);
        when(productRepository.saveAndFlush(product)).thenReturn(product);
        ProductResponse response = response(42L);
        when(productMapper.toResponse(product)).thenReturn(response);

        assertEquals(response, productService.create(request));

        assertEquals("SKU-42", product.getSku());
        assertEquals("Coffee beans", product.getName());
        assertEquals(category, product.getCategory());
        verify(categoryService).findById(9L);
    }

    @Test
    void createRejectsDuplicateSkuBeforeMappingOrCategoryLookup() {
        CreateProductRequest request = new CreateProductRequest(
                " sku-42 ", "Coffee beans", null, new BigDecimal("12.50"), 4, 9L);
        when(productRepository.existsBySkuIgnoreCase("SKU-42")).thenReturn(true);

        assertThrows(ConflictException.class, () -> productService.create(request));

        verify(productMapper, never()).toEntity(request);
        verify(categoryService, never()).findById(9L);
    }

    @Test
    void reserveAllowsExactAvailabilityAndRejectsOneMoreWithoutChangingStock() {
        Product product = product(22L, 3, true);
        ProductResponse response = response(22L);
        when(productRepository.findById(22L)).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(response);

        assertEquals(response, productService.reserveStock(22L, 1));
        assertEquals(2, product.getStockQuantity());
        assertEquals(response, productService.reserveStock(22L, 2));

        assertEquals(0, product.getStockQuantity());
        assertThrows(ConflictException.class, () -> productService.reserveStock(22L, 1));
        assertEquals(0, product.getStockQuantity());
    }

    @Test
    void reserveRejectsNonPositiveQuantitiesBeforeLoadingProduct() {
        assertThrows(BadRequestException.class, () -> productService.reserveStock(404L, 0));
        assertThrows(BadRequestException.class, () -> productService.reserveStock(404L, -1));

        verify(productRepository, never()).findById(any());
    }

    @Test
    void restoreRejectsOverflowAndLeavesStockUnchanged() {
        Product product = product(23L, Integer.MAX_VALUE, true);
        when(productRepository.findById(23L)).thenReturn(Optional.of(product));

        assertThrows(ConflictException.class, () -> productService.restoreStock(23L, 1));

        assertEquals(Integer.MAX_VALUE, product.getStockQuantity());
        verify(productRepository, never()).saveAndFlush(product);
    }

    @Test
    void restoreAddsAvailableQuantityAndRejectsNonPositiveAmounts() {
        Product product = product(26L, 4, true);
        ProductResponse response = response(26L);
        when(productRepository.findById(26L)).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(response);

        assertEquals(response, productService.restoreStock(26L, 1));

        assertEquals(5, product.getStockQuantity());
        assertThrows(BadRequestException.class, () -> productService.restoreStock(26L, 0));
        assertThrows(BadRequestException.class, () -> productService.restoreStock(26L, -1));
    }

    @Test
    void replaceTagsRejectsBlankValuesAndAcceptsEmptyReplacement() {
        Product product = product(24L, 1, true);
        product.setTags(Set.of("old"));
        when(productRepository.findById(24L)).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);
        ProductResponse response = response(24L);
        when(productMapper.toResponse(product)).thenReturn(response);

        assertThrows(BadRequestException.class,
                () -> productService.replaceTags(24L, new ReplaceProductTagsRequest(Set.of(" "))));
        assertEquals(response,
                productService.replaceTags(24L, new ReplaceProductTagsRequest(Set.of())));

        assertEquals(Set.of(), product.getTags());
    }

    @Test
    void replaceTagsTrimsLowercasesAndDeduplicatesValues() {
        Product product = product(27L, 1, true);
        when(productRepository.findById(27L)).thenReturn(Optional.of(product));
        when(productRepository.saveAndFlush(product)).thenReturn(product);

        productService.replaceTags(
                27L, new ReplaceProductTagsRequest(Set.of(" Arabica ", "arabica", " TEA ")));

        assertEquals(Set.of("arabica", "tea"), product.getTags());
    }

    @Test
    void reserveRejectsInactiveAndUnknownProducts() {
        Product inactive = product(25L, 5, false);
        when(productRepository.findById(25L)).thenReturn(Optional.of(inactive));
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ConflictException.class, () -> productService.reserveStock(25L, 1));
        assertThrows(NotFoundException.class, () -> productService.reserveStock(404L, 1));
    }

    private Product product(long id, int stock, boolean active) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", id);
        product.setStockQuantity(stock);
        product.setActive(active);
        return product;
    }

    private ProductResponse response(long id) {
        return new ProductResponse(
                id,
                "SKU-" + id,
                "Product " + id,
                null,
                BigDecimal.ONE,
                1,
                true,
                null,
                null,
                Set.of(),
                0,
                null,
                null);
    }
}
