package com.civicpulse.location.dto;

import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

/** Geographic bounding box plus the usual complaint filters. */
public record LocationFilterRequest(
        BigDecimal minLat,
        BigDecimal maxLat,
        BigDecimal minLng,
        BigDecimal maxLng,
        List<ComplaintStatus> status,
        List<Category> category,
        List<Priority> priority,
        Long departmentId,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
        Integer limit,
        Double cellSize,
        Integer minCount) {

    public ComplaintSearchCriteria toCriteria() {
        return new ComplaintSearchCriteria(status, category, priority, departmentId, null, null, null,
                createdFrom == null ? null : createdFrom.atStartOfDay().toInstant(ZoneOffset.UTC),
                createdTo == null ? null : createdTo.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC),
                minLat, maxLat, minLng, maxLng);
    }
}
