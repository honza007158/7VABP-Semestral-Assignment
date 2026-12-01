package honzacode.semester_assignment.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
}
