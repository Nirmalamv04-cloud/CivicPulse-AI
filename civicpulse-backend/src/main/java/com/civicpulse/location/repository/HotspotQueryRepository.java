package com.civicpulse.location.repository;

import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.location.dto.HotspotResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/**
 * Grid-based hotspot aggregation done in SQL: coordinates are snapped to cells of {@code cellSize} degrees and
 * grouped, so only one row per cell leaves the database. All values are bound parameters (no string concatenation
 * of user input).
 */
@Repository
public class HotspotQueryRepository {

    @PersistenceContext
    private EntityManager em;

    @SuppressWarnings("unchecked")
    public List<HotspotResponse> hotspots(ComplaintSearchCriteria f, double cellSize, int minCount, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT FLOOR(latitude / :cell) AS lat_cell, FLOOR(longitude / :cell) AS lng_cell,
                       COUNT(*) AS cnt, AVG(latitude) AS avg_lat, AVG(longitude) AS avg_lng
                FROM complaints WHERE 1 = 1
                """);
        Map<String, Object> params = new HashMap<>();
        params.put("cell", cellSize);
        params.put("minCount", (long) minCount);

        if (f.statuses() != null && !f.statuses().isEmpty()) {
            sql.append(" AND status IN (:statuses)");
            params.put("statuses", f.statuses().stream().map(Enum::name).toList());
        } else {
            sql.append(" AND status <> 'REJECTED'");
        }
        if (f.categories() != null && !f.categories().isEmpty()) {
            sql.append(" AND category IN (:categories)");
            params.put("categories", f.categories().stream().map(Enum::name).toList());
        }
        if (f.priorities() != null && !f.priorities().isEmpty()) {
            sql.append(" AND priority IN (:priorities)");
            params.put("priorities", f.priorities().stream().map(Enum::name).toList());
        }
        if (f.departmentId() != null) {
            sql.append(" AND current_department_id = :departmentId");
            params.put("departmentId", f.departmentId());
        }
        if (f.createdFrom() != null) {
            sql.append(" AND created_at >= :createdFrom");
            params.put("createdFrom", LocalDateTime.ofInstant(f.createdFrom(), ZoneOffset.UTC));
        }
        if (f.createdToExclusive() != null) {
            sql.append(" AND created_at < :createdTo");
            params.put("createdTo", LocalDateTime.ofInstant(f.createdToExclusive(), ZoneOffset.UTC));
        }
        if (f.minLat() != null) {
            sql.append(" AND latitude >= :minLat AND latitude <= :maxLat AND longitude >= :minLng AND longitude <= :maxLng");
            params.put("minLat", f.minLat());
            params.put("maxLat", f.maxLat());
            params.put("minLng", f.minLng());
            params.put("maxLng", f.maxLng());
        }
        sql.append(" GROUP BY lat_cell, lng_cell HAVING COUNT(*) >= :minCount ORDER BY cnt DESC");

        Query query = em.createNativeQuery(sql.toString());
        params.forEach(query::setParameter);
        query.setMaxResults(limit);

        List<Object[]> rows = query.getResultList();
        return rows.stream().map(r -> new HotspotResponse(
                ((Number) r[0]).longValue(),
                ((Number) r[1]).longValue(),
                ((Number) r[3]).doubleValue(),
                ((Number) r[4]).doubleValue(),
                ((Number) r[2]).longValue())).toList();
    }
}
