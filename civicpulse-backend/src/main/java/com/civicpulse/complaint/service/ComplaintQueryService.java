package com.civicpulse.complaint.service;

import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.complaint.dto.ComplaintSnapshot;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.repository.ComplaintRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only, entity-free queries for other modules (currently the AI module). */
@Service
public class ComplaintQueryService {

    private final ComplaintRepository complaintRepository;
    private final Clock clock;

    public ComplaintQueryService(ComplaintRepository complaintRepository, Clock clock) {
        this.complaintRepository = complaintRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ComplaintSnapshot snapshot(Long id) {
        return toSnapshot(complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", id)));
    }

    /** Recent, nearby, non-rejected complaints that may describe the same issue. */
    @Transactional(readOnly = true)
    public List<ComplaintSnapshot> nearbyCandidates(Long id, double radiusMeters, int lookbackDays, int limit) {
        Complaint base = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", id));
        double lat = base.getLatitude().doubleValue();
        double lng = base.getLongitude().doubleValue();
        double dLat = radiusMeters / 111_320.0;
        double dLng = radiusMeters / (111_320.0 * Math.max(0.01, Math.cos(Math.toRadians(lat))));

        return complaintRepository.findDuplicateCandidates(
                        id,
                        BigDecimal.valueOf(lat - dLat), BigDecimal.valueOf(lat + dLat),
                        BigDecimal.valueOf(lng - dLng), BigDecimal.valueOf(lng + dLng),
                        Instant.now(clock).minus(Duration.ofDays(lookbackDays)),
                        Set.of(ComplaintStatus.REJECTED),
                        PageRequest.of(0, limit))
                .stream().map(ComplaintQueryService::toSnapshot).toList();
    }

    private static ComplaintSnapshot toSnapshot(Complaint c) {
        return new ComplaintSnapshot(c.getId(), c.getTitle(), c.getDescription(), c.getLatitude().doubleValue(),
                c.getLongitude().doubleValue(), c.getCategory(), c.getCreatedAt());
    }
}
