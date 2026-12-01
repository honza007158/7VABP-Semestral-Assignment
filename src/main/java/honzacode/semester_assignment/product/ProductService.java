package honzacode.semester_assignment.product;

import honzacode.semester_assignment.product.dto.CreateProductRequest;
import honzacode.semester_assignment.product.dto.ProductResponse;
import honzacode.semester_assignment.product.dto.ReplaceProductTagsRequest;
import honzacode.semester_assignment.product.dto.UpdateProductRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;

public interface ProductService {

    PageResponse<ProductResponse> findAll(Pageable pageable, String filter);

    default PageResponse<ProductResponse> findAll(Pageable pageable) {
        return findAll(pageable, null);
    }

    ProductResponse findById(Long id);

    ProductResponse create(CreateProductRequest request);

    ProductResponse update(Long id, UpdateProductRequest request);

    ProductResponse replaceTags(Long id, ReplaceProductTagsRequest request);

    ProductResponse reserveStock(Long id, int quantity);

    ProductResponse restoreStock(Long id, int quantity);

    void delete(Long id);
}
