package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.CustomerResponse;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/customers")
@Tag(name = "Customers", description = "Customer records and loyalty details.")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    @Operation(summary = "List customers with pagination and optional filtering.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer page returned."),
            @ApiResponse(responseCode = "400", description = "The filter or pagination parameters are invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required.")
    })
    public PageResponse<CustomerResponse> findAll(
            @PageableDefault(size = 20, sort = {"lastName", "firstName"}, direction = Sort.Direction.ASC)
            Pageable pageable,
            @Parameter(
                    description = "Filter expression using comparisons, parentheses, AND, and OR.",
                    example = "lastName sw 'smi' AND loyaltyPoints ge 100")
            @RequestParam(required = false) String filter) {
        return customerService.findAll(PageableUtils.limitPageSize(pageable), filter);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer returned."),
            @ApiResponse(responseCode = "400", description = "The customer ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "404", description = "Customer not found.")
    })
    public CustomerResponse findById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Customer created."),
            @ApiResponse(responseCode = "400", description = "The request is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "409", description = "The email is already registered.")
    })
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerResponse response = customerService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer updated."),
            @ApiResponse(responseCode = "400", description = "The request or customer ID is invalid."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "404", description = "Customer not found."),
            @ApiResponse(responseCode = "409", description = "The email conflicts with an existing customer.")
    })
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody UpdateCustomerRequest request) {
        return customerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Customer deleted."),
            @ApiResponse(responseCode = "401", description = "Authentication is required."),
            @ApiResponse(responseCode = "403", description = "ADMIN role is required."),
            @ApiResponse(responseCode = "404", description = "Customer not found."),
            @ApiResponse(responseCode = "409", description = "The customer is referenced by an order.")
    })
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
