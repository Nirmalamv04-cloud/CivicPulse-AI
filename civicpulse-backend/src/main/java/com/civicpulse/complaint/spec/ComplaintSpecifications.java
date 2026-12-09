package com.civicpulse.complaint.spec;

import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.complaint.entity.Complaint;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ComplaintSpecifications {

    private ComplaintSpecifications() {
    }

    public static Specification<Complaint> matching(ComplaintSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (c.citizenId() != null) {
                predicates.add(cb.equal(root.get("citizen").get("id"), c.citizenId()));
            }
            if (c.departmentId() != null) {
                predicates.add(cb.equal(root.get("currentDepartment").get("id"), c.departmentId()));
            }
            if (c.officerId() != null) {
                predicates.add(cb.equal(root.get("currentOfficer").get("id"), c.officerId()));
            }
            if (c.statuses() != null && !c.statuses().isEmpty()) {
                predicates.add(root.get("status").in(c.statuses()));
            }
            if (c.categories() != null && !c.categories().isEmpty()) {
                predicates.add(root.get("category").in(c.categories()));
            }
            if (c.priorities() != null && !c.priorities().isEmpty()) {
                predicates.add(root.get("priority").in(c.priorities()));
            }
            if (c.createdFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), c.createdFrom()));
            }
            if (c.createdToExclusive() != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), c.createdToExclusive()));
            }
            if (c.minLat() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("latitude"), c.minLat()));
            }
            if (c.maxLat() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("latitude"), c.maxLat()));
            }
            if (c.minLng() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("longitude"), c.minLng()));
            }
            if (c.maxLng() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("longitude"), c.maxLng()));
            }
            if (c.keyword() != null && !c.keyword().isBlank()) {
                String like = "%" + escapeLike(c.keyword().trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(root.get("description")), like, '\\'),
                        cb.like(cb.lower(root.get("complaintNumber")), like, '\\')));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
