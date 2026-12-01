package honzacode.semester_assignment.order;

import honzacode.semester_assignment.order.dto.CreateOrderRequest;
import honzacode.semester_assignment.order.dto.OrderResponse;
import honzacode.semester_assignment.order.dto.UpdateOrderStatusRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;

public interface OrderService {

    PageResponse<OrderResponse> findAll(Pageable pageable, String filter);

    default PageResponse<OrderResponse> findAll(Pageable pageable) {
        return findAll(pageable, null);
    }

    OrderResponse findById(Long id);

    OrderResponse create(CreateOrderRequest request, String createdByEmail);

    OrderResponse updateStatus(Long id, UpdateOrderStatusRequest request);
}
