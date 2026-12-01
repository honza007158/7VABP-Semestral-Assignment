package honzacode.semester_assignment.order;

import honzacode.semester_assignment.order.dto.CreateOrderRequest;
import honzacode.semester_assignment.order.dto.OrderResponse;
import honzacode.semester_assignment.order.dto.UpdateOrderStatusRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import honzacode.semester_assignment.shared.web.PageableUtils;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Order creation, pricing, and status transitions.")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "List orders with pagination and optional filtering.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order page returned."),
            @ApiResponse(responseCode = "400", description = "The filter or pagination parameters are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "An authorized store role is required.")
    })
    public PageResponse<OrderResponse> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @Parameter(description = "Filter using typed comparisons, parentheses, AND, and OR.",
                    example = "status eq PAID AND totalAmount ge 100")
            @RequestParam(required = false) String filter) {
        return orderService.findAll(PageableUtils.limitPageSize(pageable), filter);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Get an order with its item snapshots.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order returned."),
            @ApiResponse(responseCode = "400", description = "The order ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "An authorized store role is required."),
            @ApiResponse(responseCode = "404", description = "Order not found.")
    })
    public OrderResponse findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Create an order and reserve stock.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Order created and stock reserved."),
            @ApiResponse(responseCode = "400", description = "The order request is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "An authorized store role is required."),
            @ApiResponse(responseCode = "404", description = "Customer or product not found."),
            @ApiResponse(responseCode = "409", description = "Stock or product state conflicts with the request.")
    })
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        OrderResponse response = orderService.create(request, authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('CASHIER', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Mark a new order as paid or cancel it.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order status updated."),
            @ApiResponse(responseCode = "400", description = "The requested status is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "An authorized store role is required."),
            @ApiResponse(responseCode = "404", description = "Order not found."),
            @ApiResponse(responseCode = "409", description = "The order cannot transition from its current status.")
    })
    public OrderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderService.updateStatus(id, request);
    }
}
