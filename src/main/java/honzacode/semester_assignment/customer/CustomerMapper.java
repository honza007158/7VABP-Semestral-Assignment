package honzacode.semester_assignment.customer;

import honzacode.semester_assignment.customer.dto.CreateCustomerRequest;
import honzacode.semester_assignment.customer.dto.CustomerResponse;
import honzacode.semester_assignment.customer.dto.UpdateCustomerRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
interface CustomerMapper {

    CustomerResponse toResponse(Customer customer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "loyaltyPoints", ignore = true)
    @Mapping(target = "registeredAt", ignore = true)
    Customer toEntity(CreateCustomerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "loyaltyPoints", ignore = true)
    @Mapping(target = "registeredAt", ignore = true)
    void updateEntity(UpdateCustomerRequest request, @MappingTarget Customer customer);
}
