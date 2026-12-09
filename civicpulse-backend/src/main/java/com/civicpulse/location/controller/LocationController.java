package com.civicpulse.location.controller;

import com.civicpulse.location.dto.HotspotResponse;
import com.civicpulse.location.dto.LocationFilterRequest;
import com.civicpulse.location.dto.MapMarkersResponse;
import com.civicpulse.location.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/locations")
@PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
@Tag(name = "Location intelligence", description = "Map markers and hotspot analytics")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/complaints")
    @Operation(summary = "Complaints inside a bounding box as map markers")
    public MapMarkersResponse markers(@ParameterObject LocationFilterRequest request) {
        return locationService.markers(request);
    }

    @GetMapping("/hotspots")
    @Operation(summary = "Complaint hotspots aggregated on a lat/lng grid (cellSize in degrees)")
    public List<HotspotResponse> hotspots(@ParameterObject LocationFilterRequest request) {
        return locationService.hotspots(request);
    }
}
