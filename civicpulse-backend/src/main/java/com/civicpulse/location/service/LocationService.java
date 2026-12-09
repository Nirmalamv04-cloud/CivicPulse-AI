package com.civicpulse.location.service;

import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.complaint.spec.ComplaintSpecifications;
import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.location.dto.HotspotResponse;
import com.civicpulse.location.dto.LocationFilterRequest;
import com.civicpulse.location.dto.MapMarkerResponse;
import com.civicpulse.location.dto.MapMarkersResponse;
import com.civicpulse.location.repository.HotspotQueryRepository;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import java.util.EnumSet;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocationService {

    private static final int MAX_HOTSPOTS = 500;

    private final ComplaintRepository complaintRepository;
    private final HotspotQueryRepository hotspotRepository;
    private final CurrentUserProvider currentUser;
    private final CivicPulseProperties.LocationSettings settings;

    public LocationService(ComplaintRepository complaintRepository, HotspotQueryRepository hotspotRepository,
                           CurrentUserProvider currentUser, CivicPulseProperties properties) {
        this.complaintRepository = complaintRepository;
        this.hotspotRepository = hotspotRepository;
        this.currentUser = currentUser;
        this.settings = properties.location();
    }

    /** Complaints inside the requested bounds, as lightweight map markers (capped at max-map-markers). */
    @Transactional(readOnly = true)
    public MapMarkersResponse markers(LocationFilterRequest request) {
        ComplaintSearchCriteria criteria = scope(request.toCriteria());
        validateBounds(criteria);
        if (criteria.statuses() == null || criteria.statuses().isEmpty()) {
            criteria = criteria.withStatuses(List.copyOf(EnumSet.complementOf(EnumSet.of(ComplaintStatus.REJECTED))));
        }

        int limit = request.limit() == null ? settings.maxMapMarkers()
                : Math.min(Math.max(request.limit(), 1), settings.maxMapMarkers());
        Page<Complaint> page = complaintRepository.findAll(ComplaintSpecifications.matching(criteria),
                PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<MapMarkerResponse> markers = page.getContent().stream()
                .map(c -> new MapMarkerResponse(c.getId(), c.getComplaintNumber(), c.getTitle(), c.getLatitude(),
                        c.getLongitude(), c.getCategory(), c.getPriority(), c.getStatus()))
                .toList();
        return new MapMarkersResponse(markers, markers.size(), page.getTotalElements(),
                page.getTotalElements() > markers.size());
    }

    @Transactional(readOnly = true)
    public List<HotspotResponse> hotspots(LocationFilterRequest request) {
        ComplaintSearchCriteria criteria = scope(request.toCriteria());
        validateBounds(criteria);
        return hotspots(criteria, request.cellSize(), request.minCount(), MAX_HOTSPOTS);
    }

    /** Also used by the analytics module (criteria must already be scoped by the caller). */
    @Transactional(readOnly = true)
    public List<HotspotResponse> hotspots(ComplaintSearchCriteria criteria, Double cellSize, Integer minCount,
                                          Integer limit) {
        double cell = cellSize == null ? settings.hotspotCellSizeDegrees() : cellSize;
        if (cell < 0.0005 || cell > 5.0) {
            throw new BadRequestException("cellSize must be between 0.0005 and 5 degrees");
        }
        int min = minCount == null ? 1 : Math.max(minCount, 1);
        int max = limit == null ? MAX_HOTSPOTS : Math.min(Math.max(limit, 1), MAX_HOTSPOTS);
        return hotspotRepository.hotspots(criteria, cell, min, max);
    }

    /** Officers only ever see their own department's complaints. */
    private ComplaintSearchCriteria scope(ComplaintSearchCriteria criteria) {
        AuthenticatedUser actor = currentUser.require();
        if (actor.isOfficer()) {
            return criteria.withDepartmentId(actor.getDepartmentId() != null ? actor.getDepartmentId() : -1L);
        }
        return criteria;
    }

    private void validateBounds(ComplaintSearchCriteria c) {
        boolean any = c.minLat() != null || c.maxLat() != null || c.minLng() != null || c.maxLng() != null;
        if (!any) {
            return;
        }
        if (c.minLat() == null || c.maxLat() == null || c.minLng() == null || c.maxLng() == null) {
            throw new BadRequestException("minLat, maxLat, minLng and maxLng must all be provided together");
        }
        if (c.minLat().compareTo(c.maxLat()) > 0 || c.minLng().compareTo(c.maxLng()) > 0) {
            throw new BadRequestException("Minimum bounds must not exceed maximum bounds");
        }
        if (c.minLat().doubleValue() < -90 || c.maxLat().doubleValue() > 90
                || c.minLng().doubleValue() < -180 || c.maxLng().doubleValue() > 180) {
            throw new BadRequestException("Bounds are outside valid latitude/longitude ranges");
        }
    }
}
