package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.CustomerResponse;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
import honzacode.semester_assignment.shared.web.PageResponse;
import org.springframework.data.domain.Pageable;

public interface CustomerService {

    PageResponse<CustomerResponse> findAll(Pageable pageable, String filter);

    default PageResponse<CustomerResponse> findAll(Pageable pageable) {
        return findAll(pageable, null);
    }

    CustomerResponse findById(Long id);

    CustomerResponse create(CreateCustomerRequest request);

    CustomerResponse update(Long id, UpdateCustomerRequest request);

    void delete(Long id);
}
