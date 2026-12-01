package honzacode.semester_assignment.report;

import honzacode.semester_assignment.report.dto.CampaignPerformanceResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
class CampaignPerformanceQuery {

    private static final String CAMPAIGN_PERFORMANCE_SQL = """
            SELECT c.id AS campaign_id,
                   c.name AS campaign_name,
                   COALESCE(SUM(CASE WHEN o.status = 'PAID' THEN oi.quantity ELSE 0 END), 0) AS items_sold,
                   COALESCE(SUM(CASE WHEN o.status = 'PAID' THEN oi.discount_applied ELSE 0 END), 0.00)
                       AS total_discount_given
            FROM campaigns c
            LEFT JOIN order_items oi ON oi.campaign_id = c.id
            LEFT JOIN orders o ON o.id = oi.order_id
            GROUP BY c.id, c.name
            ORDER BY c.id
            """;

    private final JdbcTemplate jdbcTemplate;

    CampaignPerformanceQuery(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    List<CampaignPerformanceResponse> findCampaignPerformance() {
        return jdbcTemplate.query(CAMPAIGN_PERFORMANCE_SQL, (resultSet, rowNumber) ->
                new CampaignPerformanceResponse(
                        resultSet.getLong("campaign_id"),
                        resultSet.getString("campaign_name"),
                        resultSet.getLong("items_sold"),
                        resultSet.getBigDecimal("total_discount_given")));
    }
}
