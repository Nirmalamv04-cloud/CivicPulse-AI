package com.civicpulse.analytics.repository;

import com.civicpulse.analytics.dto.AnalyticsFilter;
import com.civicpulse.analytics.dto.Granularity;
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
 * All dashboard numbers are computed with GROUP BY aggregations in the database; no entity is ever loaded.
 * Filter values are always bound parameters. The only concatenated SQL fragments are fixed literals chosen
 * by code (column names, DATE_FORMAT patterns from an enum).
 */
@Repository
public class AnalyticsQueryRepository {

    @PersistenceContext
    private EntityManager em;

    // ---------- JPQL aggregations ----------

    public List<Object[]> countByStatus(AnalyticsFilter f) {
        return jpql("select c.status, count(c) from Complaint c where 1 = 1", f,
                " group by c.status");
    }

    public List<Object[]> countByCategory(AnalyticsFilter f) {
        return jpql("select c.category, count(c) from Complaint c where 1 = 1", f,
                " group by c.category order by count(c) desc");
    }

    public List<Object[]> countByPriority(AnalyticsFilter f) {
        return jpql("select c.priority, count(c) from Complaint c where 1 = 1", f,
                " group by c.priority order by count(c) desc");
    }

    public List<Object[]> countByDepartment(AnalyticsFilter f) {
        return jpql("select d.id, d.name, count(c) from Complaint c join c.currentDepartment d where 1 = 1", f,
                " group by d.id, d.name order by count(c) desc");
    }

    public long countUnassigned(AnalyticsFilter f) {
        List<Object[]> rows = jpql("select count(c) from Complaint c where c.currentDepartment is null", f, "");
        // single-column result comes back as Object, normalised by jpql()
        return rows.isEmpty() ? 0 : ((Number) rows.get(0)[0]).longValue();
    }

    @SuppressWarnings("unchecked")
    private List<Object[]> jpql(String base, AnalyticsFilter f, String suffix) {
        StringBuilder q = new StringBuilder(base);
        Map<String, Object> params = new HashMap<>();
        if (f.from() != null) {
            q.append(" and c.createdAt >= :from");
            params.put("from", f.from());
        }
        if (f.toExclusive() != null) {
            q.append(" and c.createdAt < :to");
            params.put("to", f.toExclusive());
        }
        if (f.departmentId() != null) {
            q.append(" and c.currentDepartment.id = :dept");
            params.put("dept", f.departmentId());
        }
        q.append(suffix);

        Query query = em.createQuery(q.toString());
        params.forEach(query::setParameter);
        List<Object> rows = query.getResultList();
        return rows.stream()
                .map(r -> r instanceof Object[] arr ? arr : new Object[]{r})
                .toList();
    }

    // ---------- native SQL aggregations (time arithmetic) ----------

    /** Row: avg, min, max (seconds) and count over complaints that have been resolved. */
    public Object[] resolutionStats(AnalyticsFilter f) {
        Map<String, Object> params = new HashMap<>();
        String where = resolvedWhere(f, params);
        Query q = em.createNativeQuery("""
                SELECT AVG(TIMESTAMPDIFF(SECOND, created_at, resolved_at)),
                       MIN(TIMESTAMPDIFF(SECOND, created_at, resolved_at)),
                       MAX(TIMESTAMPDIFF(SECOND, created_at, resolved_at)),
                       COUNT(*)
                FROM complaints WHERE resolved_at IS NOT NULL""" + where);
        params.forEach(q::setParameter);
        return (Object[]) q.getSingleResult();
    }

    /** Rows: category, count, avg seconds. */
    @SuppressWarnings("unchecked")
    public List<Object[]> resolutionByCategory(AnalyticsFilter f) {
        Map<String, Object> params = new HashMap<>();
        String where = resolvedWhere(f, params);
        Query q = em.createNativeQuery("""
                SELECT category, COUNT(*), AVG(TIMESTAMPDIFF(SECOND, created_at, resolved_at))
                FROM complaints WHERE resolved_at IS NOT NULL""" + where + " GROUP BY category ORDER BY COUNT(*) DESC");
        params.forEach(q::setParameter);
        return q.getResultList();
    }

    /** Rows: period label, count - grouped by creation time. */
    public List<Object[]> createdPerPeriod(AnalyticsFilter f, Granularity g) {
        return perPeriod("created_at", f, g);
    }

    /** Rows: period label, count - grouped by resolution time. */
    public List<Object[]> resolvedPerPeriod(AnalyticsFilter f, Granularity g) {
        return perPeriod("resolved_at", f, g);
    }

    @SuppressWarnings("unchecked")
    private List<Object[]> perPeriod(String column, AnalyticsFilter f, Granularity g) {
        // 'column' is one of two literals chosen by the two callers above, never user input.
        Map<String, Object> params = new HashMap<>();
        StringBuilder sql = new StringBuilder("SELECT DATE_FORMAT(" + column + ", '" + g.mysqlFormat() + "') AS period, "
                + "COUNT(*) FROM complaints WHERE " + column + " IS NOT NULL");
        if (f.from() != null) {
            sql.append(" AND ").append(column).append(" >= :from");
            params.put("from", LocalDateTime.ofInstant(f.from(), ZoneOffset.UTC));
        }
        if (f.toExclusive() != null) {
            sql.append(" AND ").append(column).append(" < :to");
            params.put("to", LocalDateTime.ofInstant(f.toExclusive(), ZoneOffset.UTC));
        }
        if (f.departmentId() != null) {
            sql.append(" AND current_department_id = :dept");
            params.put("dept", f.departmentId());
        }
        sql.append(" GROUP BY period ORDER BY period");
        Query q = em.createNativeQuery(sql.toString());
        params.forEach(q::setParameter);
        return q.getResultList();
    }

    private String resolvedWhere(AnalyticsFilter f, Map<String, Object> params) {
        StringBuilder sb = new StringBuilder();
        if (f.from() != null) {
            sb.append(" AND created_at >= :from");
            params.put("from", LocalDateTime.ofInstant(f.from(), ZoneOffset.UTC));
        }
        if (f.toExclusive() != null) {
            sb.append(" AND created_at < :to");
            params.put("to", LocalDateTime.ofInstant(f.toExclusive(), ZoneOffset.UTC));
        }
        if (f.departmentId() != null) {
            sb.append(" AND current_department_id = :dept");
            params.put("dept", f.departmentId());
        }
        return sb.toString();
    }
}
