package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FilterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerServiceTest {

    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final CustomerMapper customerMapper = mock(CustomerMapper.class);
    private final FilterService filterService = mock(FilterService.class);
    private CustomerServiceImpl customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerServiceImpl(customerRepository, customerMapper, filterService);
    }

    @Test
    void createNormalizesEmailBeforeCheckingUniquenessAndSaving() {
        CreateCustomerRequest request = new CreateCustomerRequest("Ada", "Lovelace", "  ADA@Example.COM  ");
        Customer customer = new Customer();
        when(customerRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(customerMapper.toEntity(request)).thenReturn(customer);
        when(customerRepository.save(customer)).thenReturn(customer);

        customerService.create(request);

        assertEquals("ada@example.com", customer.getEmail());
        verify(customerRepository).existsByEmailIgnoreCase("ada@example.com");
    }

    @Test
    void updateAllowsItsOwnEmailAndExcludesCurrentIdFromUniquenessCheck() {
        Customer customer = customer(12L, "ada@example.com");
        when(customerRepository.findById(12L)).thenReturn(Optional.of(customer));
        when(customerRepository.existsByEmailIgnoreCaseAndIdNot("ada@example.com", 12L)).thenReturn(false);

        customerService.update(12L, new UpdateCustomerRequest("Augusta", "Lovelace", "ADA@example.com"));

        assertEquals("ada@example.com", customer.getEmail());
        verify(customerRepository).existsByEmailIgnoreCaseAndIdNot("ada@example.com", 12L);
    }

    @Test
    void createRejectsDuplicateEmailAndUpdateRejectsUnknownCustomer() {
        when(customerRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> customerService.create(
                new CreateCustomerRequest("Ada", "Lovelace", "ADA@example.com")));
        assertThrows(NotFoundException.class, () -> customerService.update(
                404L, new UpdateCustomerRequest("Ada", "Lovelace", "ada@example.com")));
    }

    private Customer customer(long id, String email) {
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", id);
        customer.setEmail(email);
        return customer;
    }
}
