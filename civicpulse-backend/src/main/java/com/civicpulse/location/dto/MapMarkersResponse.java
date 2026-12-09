package com.civicpulse.location.dto;

import java.util.List;

public record MapMarkersResponse(List<MapMarkerResponse> markers, int returned, long total, boolean truncated) {
}
