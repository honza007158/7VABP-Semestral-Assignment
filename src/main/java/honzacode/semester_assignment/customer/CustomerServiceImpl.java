package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.CustomerResponse;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.filter.FieldRegistry;
import honzacode.semester_assignment.shared.filter.FilterField;
import honzacode.semester_assignment.shared.filter.FilterService;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;

@Service
class CustomerServiceImpl implements CustomerService {

    private static final FieldRegistry<Customer> FILTER_FIELDS = new FieldRegistry<>(Map.of(
            "id", FilterField.number("id", Long.class),
            "firstName", FilterField.text("firstName"),
            "lastName", FilterField.text("lastName"),
            "email", FilterField.text("email"),
            "loyaltyPoints", FilterField.number("loyaltyPoints", Long.class),
            "registeredAt", FilterField.date("registeredAt", java.time.Instant.class)));

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;
    private final FilterService filterService;

    CustomerServiceImpl(
            CustomerRepository customerRepository,
            CustomerMapper customerMapper,
            FilterService filterService) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
        this.filterService = filterService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> findAll(Pageable pageable, String filter) {
        return PageResponse.from(customerRepository.findAll(
                filterService.specification(filter, FILTER_FIELDS), pageable).map(customerMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return customerMapper.toResponse(getCustomer(id));
    }

    @Override
    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailIsAvailable(email, null);
        Customer customer = customerMapper.toEntity(request);
        customer.setEmail(email);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = getCustomer(id);
        String email = normalizeEmail(request.email());
        ensureEmailIsAvailable(email, id);
        customerMapper.updateEntity(request, customer);
        customer.setEmail(email);
        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Customer customer = getCustomer(id);
        customerRepository.delete(customer);
        customerRepository.flush();
    }

    private Customer getCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Customer " + id + " was not found."));
    }

    private void ensureEmailIsAvailable(String email, Long currentId) {
        boolean alreadyExists = currentId == null
                ? customerRepository.existsByEmailIgnoreCase(email)
                : customerRepository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (alreadyExists) {
            throw new ConflictException("A customer with this email already exists.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
