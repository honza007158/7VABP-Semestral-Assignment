package honzacode.semester_assignment.product;

import honzacode.semester_assignment.category.CategoryService;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.filter.FilterService;
import jakarta.persistence.EntityManager;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StockPropertiesTest {

    @Property(tries = 150)
    void reservingAndRestoringAnAvailableQuantityPreservesStartingStock(
            @ForAll("validReservations") StockReservation reservation) {
        Product product = productWithStock(reservation.stock());
        ProductServiceImpl service = productService(product);

        service.reserveStock(1L, reservation.quantity());
        assertEquals(reservation.stock() - reservation.quantity(), product.getStockQuantity());
        service.restoreStock(1L, reservation.quantity());

        assertEquals(reservation.stock(), product.getStockQuantity());
    }

    @Property(tries = 150)
    void overReservationFailsWithoutChangingStock(
            @ForAll("stocks") int stock,
            @ForAll("overages") int overage) {
        Product product = productWithStock(stock);
        ProductServiceImpl service = productService(product);

        assertThrows(ConflictException.class, () -> service.reserveStock(1L, stock + overage));

        assertEquals(stock, product.getStockQuantity());
    }

    @Provide
    Arbitrary<StockReservation> validReservations() {
        return Arbitraries.integers().between(1, 1_000_000)
                .flatMap(stock -> Arbitraries.integers().between(1, stock)
                        .map(quantity -> new StockReservation(stock, quantity)));
    }

    @Provide
    Arbitrary<Integer> stocks() {
        return Arbitraries.integers().between(0, 100_000);
    }

    @Provide
    Arbitrary<Integer> overages() {
        return Arbitraries.integers().between(1, 100_000);
    }

    private ProductServiceImpl productService(Product product) {
        ProductRepository repository = mock(ProductRepository.class);
        when(repository.findById(anyLong())).thenReturn(Optional.of(product));
        when(repository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        return new ProductServiceImpl(
                repository,
                mock(ProductMapper.class),
                mock(CategoryService.class),
                mock(EntityManager.class),
                mock(FilterService.class));
    }

    private Product productWithStock(int stock) {
        Product product = new Product();
        product.setStockQuantity(stock);
        product.setActive(true);
        return product;
    }

    private record StockReservation(int stock, int quantity) {
    }
}
