package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.CustomerResponse;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
import honzacode.semester_assignment.shared.exception.ConflictException;
import honzacode.semester_assignment.shared.exception.NotFoundException;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    CustomerServiceImpl(CustomerRepository customerRepository, CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.customerMapper = customerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> findAll(Pageable pageable) {
        return PageResponse.from(customerRepository.findAll(pageable).map(customerMapper::toResponse));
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
