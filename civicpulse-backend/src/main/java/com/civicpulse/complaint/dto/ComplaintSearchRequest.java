package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

/** Query-string filters, pagination and sorting for complaint lists. All fields are optional. */
public record ComplaintSearchRequest(
        List<ComplaintStatus> status,
        List<Category> category,
        List<Priority> priority,
        Long departmentId,
        Long officerId,
        String keyword,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdTo,
        BigDecimal minLat,
        BigDecimal maxLat,
        BigDecimal minLng,
        BigDecimal maxLng,
        Integer page,
        Integer size,
        String sortBy,
        String direction) {

    public ComplaintSearchCriteria toCriteria() {
        return new ComplaintSearchCriteria(
                status, category, priority, departmentId, officerId, null, keyword,
                createdFrom == null ? null : createdFrom.atStartOfDay().toInstant(ZoneOffset.UTC),
                createdTo == null ? null : createdTo.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC),
                minLat, maxLat, minLng, maxLng);
    }
}
