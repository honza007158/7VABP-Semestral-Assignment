package honzacode.semester_assignment.product;

import honzacode.semester_assignment.category.Category;
import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.product.dto.ReplaceProductTagsRequest;
import honzacode.semester_assignment.product.dto.UpdateProductRequest;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FieldRegistry;
import honzacode.semester_assignment.shared.filter.FilterField;
import honzacode.semester_assignment.shared.filter.FilterService;
import honzacode.semester_assignment.shared.web.PageResponse;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
class ProductServiceImpl implements ProductService {

    private static final FieldRegistry<Product> FILTER_FIELDS = new FieldRegistry<>(Map.of(
            "id", FilterField.number("id", Long.class),
            "sku", FilterField.text("sku"),
            "name", FilterField.text("name"),
            "description", FilterField.text("description"),
            "price", FilterField.number("price", java.math.BigDecimal.class),
            "stockQuantity", FilterField.number("stockQuantity", Integer.class),
            "active", FilterField.bool("active"),
            "categoryId", FilterField.number("category.id", Long.class),
            "category.name", FilterField.text("category.name"),
            "tags", FilterField.stringCollection("tags")));

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryService categoryService;
    private final EntityManager entityManager;
    private final FilterService filterService;

    ProductServiceImpl(
            ProductRepository productRepository,
            ProductMapper productMapper,
            CategoryService categoryService,
            EntityManager entityManager,
            FilterService filterService) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.categoryService = categoryService;
        this.entityManager = entityManager;
        this.filterService = filterService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> findAll(Pageable pageable, String filter) {
        return PageResponse.from(productRepository.findAll(
                filterService.specification(filter, FILTER_FIELDS), pageable).map(productMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productMapper.toResponse(getProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String sku = normalizeSku(request.sku());
        ensureSkuIsAvailable(sku, null);
        categoryService.findById(request.categoryId());

        Product product = productMapper.toEntity(request);
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setCategory(entityManager.getReference(Category.class, request.categoryId()));
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = getProduct(id);
        String sku = normalizeSku(request.sku());
        ensureSkuIsAvailable(sku, id);
        categoryService.findById(request.categoryId());

        productMapper.updateEntity(request, product);
        product.setSku(sku);
        product.setName(request.name().trim());
        product.setCategory(entityManager.getReference(Category.class, request.categoryId()));
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponse replaceTags(Long id, ReplaceProductTagsRequest request) {
        Product product = getProduct(id);
        product.setTags(normalizeTags(request.tags()));
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponse reserveStock(Long id, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Reserved quantity must be greater than zero.");
        }
        Product product = getProduct(id);
        if (!product.isActive()) {
            throw new ConflictException("Inactive products cannot be reserved.");
        }
        if (product.getStockQuantity() < quantity) {
            throw new ConflictException("Insufficient stock for product " + id + ".");
        }
        product.setStockQuantity(product.getStockQuantity() - quantity);
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponse restoreStock(Long id, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Restored quantity must be greater than zero.");
        }
        Product product = getProduct(id);
        try {
            product.setStockQuantity(Math.addExact(product.getStockQuantity(), quantity));
        } catch (ArithmeticException exception) {
            throw new ConflictException("Restoring stock would exceed the supported quantity.");
        }
        return productMapper.toResponse(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = getProduct(id);
        product.setActive(false);
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " was not found."));
    }

    private void ensureSkuIsAvailable(String sku, Long currentId) {
        boolean alreadyExists = currentId == null
                ? productRepository.existsBySkuIgnoreCase(sku)
                : productRepository.existsBySkuIgnoreCaseAndIdNot(sku, currentId);
        if (alreadyExists) {
            throw new ConflictException("A product with this SKU already exists.");
        }
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = tags.stream()
                .map(tag -> tag.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(TreeSet::new));
        if (normalized.stream().anyMatch(String::isEmpty)) {
            throw new BadRequestException("Product tags cannot be blank.");
        }
        return new LinkedHashSet<>(normalized);
    }

    private String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }
}
