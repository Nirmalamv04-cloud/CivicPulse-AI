package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Internal, already-scoped search filter consumed by {@code ComplaintSpecifications}. */
public record ComplaintSearchCriteria(
        List<ComplaintStatus> statuses,
        List<Category> categories,
        List<Priority> priorities,
        Long departmentId,
        Long officerId,
        Long citizenId,
        String keyword,
        Instant createdFrom,
        Instant createdToExclusive,
        BigDecimal minLat,
        BigDecimal maxLat,
        BigDecimal minLng,
        BigDecimal maxLng) {

    public ComplaintSearchCriteria withDepartmentId(Long id) {
        return new ComplaintSearchCriteria(statuses, categories, priorities, id, officerId, citizenId, keyword,
                createdFrom, createdToExclusive, minLat, maxLat, minLng, maxLng);
    }

    public ComplaintSearchCriteria withCitizenId(Long id) {
        return new ComplaintSearchCriteria(statuses, categories, priorities, departmentId, officerId, id, keyword,
                createdFrom, createdToExclusive, minLat, maxLat, minLng, maxLng);
    }

    public ComplaintSearchCriteria withOfficerId(Long id) {
        return new ComplaintSearchCriteria(statuses, categories, priorities, departmentId, id, citizenId, keyword,
                createdFrom, createdToExclusive, minLat, maxLat, minLng, maxLng);
    }

    public ComplaintSearchCriteria withStatuses(List<ComplaintStatus> newStatuses) {
        return new ComplaintSearchCriteria(newStatuses, categories, priorities, departmentId, officerId, citizenId,
                keyword, createdFrom, createdToExclusive, minLat, maxLat, minLng, maxLng);
    }
}
