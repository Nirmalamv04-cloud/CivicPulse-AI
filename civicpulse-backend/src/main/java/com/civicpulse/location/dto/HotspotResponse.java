package com.civicpulse.location.dto;

/** One grid cell of the hotspot aggregation; center is the centroid of the complaints inside the cell. */
public record HotspotResponse(
        long cellLatIndex,
        long cellLngIndex,
        double centerLatitude,
        double centerLongitude,
        long count) {
}
