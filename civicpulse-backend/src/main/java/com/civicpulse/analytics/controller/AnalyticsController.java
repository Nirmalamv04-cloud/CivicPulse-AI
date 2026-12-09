package com.civicpulse.analytics.controller;

import com.civicpulse.analytics.dto.DistributionItem;
import com.civicpulse.analytics.dto.Granularity;
import com.civicpulse.analytics.dto.ResolutionTimeResponse;
import com.civicpulse.analytics.dto.SummaryResponse;
import com.civicpulse.analytics.dto.TrendPoint;
import com.civicpulse.analytics.service.AnalyticsService;
import com.civicpulse.location.dto.HotspotResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
@Tag(name = "Analytics", description = "Dashboard aggregations (officers see their own department only)")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Total, pending, resolved and rejected complaints plus counts per status")
    public SummaryResponse summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.summary(from, to);
    }

    @GetMapping("/by-category")
    @Operation(summary = "Complaint distribution by category")
    public List<DistributionItem> byCategory(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.byCategory(from, to);
    }

    @GetMapping("/by-department")
    @Operation(summary = "Complaint distribution by department")
    public List<DistributionItem> byDepartment(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.byDepartment(from, to);
    }

    @GetMapping("/by-priority")
    @Operation(summary = "Complaint distribution by priority")
    public List<DistributionItem> byPriority(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.byPriority(from, to);
    }

    @GetMapping("/resolution-time")
    @Operation(summary = "Average / min / max resolution time in hours, overall and per category")
    public ResolutionTimeResponse resolutionTime(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.resolutionTime(from, to);
    }

    @GetMapping("/trends")
    @Operation(summary = "Created vs resolved complaints per DAY / WEEK / MONTH (default: last 90 days)")
    public List<TrendPoint> trends(
            @RequestParam(required = false) Granularity granularity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.trends(granularity, from, to);
    }

    @GetMapping("/geo-distribution")
    @Operation(summary = "Geographical complaint distribution as grid cells (cellSize in degrees)")
    public List<HotspotResponse> geoDistribution(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Double cellSize,
            @RequestParam(required = false) Integer limit) {
        return analyticsService.geoDistribution(from, to, cellSize, limit);
    }
}
