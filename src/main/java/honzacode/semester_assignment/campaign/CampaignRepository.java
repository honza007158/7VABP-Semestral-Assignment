package honzacode.semester_assignment.campaign;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

interface CampaignRepository extends JpaRepository<Campaign, Long> {

    @Query(
            value = "select c from Campaign c join c.products cp where cp.product.id = :productId",
            countQuery = "select count(c) from Campaign c join c.products cp where cp.product.id = :productId"
    )
    Page<Campaign> findPageByProductId(@Param("productId") Long productId, Pageable pageable);

    @Query("select c from Campaign c where c.status = :status and c.startDate <= :today and c.endDate >= :today")
    List<Campaign> findActiveOn(
            @Param("status") CampaignStatus status,
            @Param("today") LocalDate today);

    @Query("""
            select distinct c from Campaign c join c.products cp
            where c.status = :status and c.startDate <= :today and c.endDate >= :today
            and cp.product.id in :productIds
            """)
    List<Campaign> findActiveContainingProducts(
            @Param("status") CampaignStatus status,
            @Param("today") LocalDate today,
            @Param("productIds") Set<Long> productIds);
}
