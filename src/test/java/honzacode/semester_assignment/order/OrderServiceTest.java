package honzacode.semester_assignment.order;

import honzacode.semester_assignment.auth.AuthService;
import honzacode.semester_assignment.campaign.CampaignService;
import honzacode.semester_assignment.customer.CustomerService;
import honzacode.semester_assignment.order.dto.UpdateOrderStatusRequest;
import honzacode.semester_assignment.product.ProductService;
import honzacode.semester_assignment.shared.exception.BadRequestException;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FilterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final AuthService authService = mock(AuthService.class);
    private final CustomerService customerService = mock(CustomerService.class);
    private final ProductService productService = mock(ProductService.class);
    private final CampaignService campaignService = mock(CampaignService.class);
    private final PricingService pricingService = mock(PricingService.class);
    private final FilterService filterService = mock(FilterService.class);
    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(
                orderRepository, orderMapper, authService, customerService, productService,
                campaignService, pricingService, filterService);
    }

    @Test
    void cancellationRestoresItemsOnceInProductIdOrder() {
        Order order = orderWithItems();
        when(orderRepository.findById(11L)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        orderService.updateStatus(11L, new UpdateOrderStatusRequest(OrderStatus.CANCELLED));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        InOrder restorationOrder = inOrder(productService);
        restorationOrder.verify(productService).restoreStock(2L, 3);
        restorationOrder.verify(productService).restoreStock(8L, 1);
        verify(orderRepository).saveAndFlush(order);
    }

    @Test
    void paymentDoesNotRestoreStock() {
        Order order = orderWithItems();
        when(orderRepository.findById(12L)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        orderService.updateStatus(12L, new UpdateOrderStatusRequest(OrderStatus.PAID));

        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(productService, never()).restoreStock(2L, 3);
        verify(productService, never()).restoreStock(8L, 1);
    }

    @Test
    void rejectsInvalidRepeatedAndUnknownStatusTransitions() {
        Order order = orderWithItems();
        when(orderRepository.findById(13L)).thenReturn(Optional.of(order));
        when(orderRepository.findById(14L)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class,
                () -> orderService.updateStatus(13L, new UpdateOrderStatusRequest(OrderStatus.NEW)));
        order.setStatus(OrderStatus.PAID);
        assertThrows(ConflictException.class,
                () -> orderService.updateStatus(13L, new UpdateOrderStatusRequest(OrderStatus.CANCELLED)));
        assertThrows(ConflictException.class,
                () -> orderService.updateStatus(13L, new UpdateOrderStatusRequest(OrderStatus.PAID)));
        assertThrows(NotFoundException.class,
                () -> orderService.updateStatus(14L, new UpdateOrderStatusRequest(OrderStatus.PAID)));
        verify(orderRepository, never()).saveAndFlush(order);
        verify(productService, never()).restoreStock(2L, 3);
    }

    private Order orderWithItems() {
        Order order = new Order(3L, 4L, new BigDecimal("100.00"), BigDecimal.ZERO);
        order.addItem(new OrderItem(8L, 1, new BigDecimal("25.00"), BigDecimal.ZERO, null));
        order.addItem(new OrderItem(2L, 3, new BigDecimal("25.00"), BigDecimal.ZERO, null));
        return order;
    }
}
