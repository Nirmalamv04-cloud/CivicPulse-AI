package com.civicpulse.analytics.service;

import com.civicpulse.analytics.dto.AnalyticsFilter;
import com.civicpulse.analytics.dto.DistributionItem;
import com.civicpulse.analytics.dto.Granularity;
import com.civicpulse.analytics.dto.ResolutionTimeResponse;
import com.civicpulse.analytics.dto.SummaryResponse;
import com.civicpulse.analytics.dto.TrendPoint;
import com.civicpulse.analytics.repository.AnalyticsQueryRepository;
import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.location.dto.HotspotResponse;
import com.civicpulse.location.service.LocationService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only analytics. Officers are automatically limited to their own department. */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final double SECONDS_PER_HOUR = 3600.0;

    private final AnalyticsQueryRepository repository;
    private final LocationService locationService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public AnalyticsService(AnalyticsQueryRepository repository, LocationService locationService,
                            CurrentUserProvider currentUser, Clock clock) {
        this.repository = repository;
        this.locationService = locationService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    public SummaryResponse summary(LocalDate from, LocalDate to) {
        AnalyticsFilter f = filter(from, to);
        Map<ComplaintStatus, Long> byStatus = new EnumMap<>(ComplaintStatus.class);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : repository.countByStatus(f)) {
            byStatus.put((ComplaintStatus) row[0], ((Number) row[1]).longValue());
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long pending = ComplaintStatus.OPEN.stream().mapToLong(byStatus::get).sum();
        long resolved = byStatus.get(ComplaintStatus.RESOLVED) + byStatus.get(ComplaintStatus.CLOSED);
        return new SummaryResponse(total, pending, resolved, byStatus.get(ComplaintStatus.REJECTED), byStatus);
    }

    public List<DistributionItem> byCategory(LocalDate from, LocalDate to) {
        return repository.countByCategory(filter(from, to)).stream()
                .map(r -> new DistributionItem(r[0].toString(), r[0].toString(), ((Number) r[1]).longValue())).toList();
    }

    public List<DistributionItem> byPriority(LocalDate from, LocalDate to) {
        return repository.countByPriority(filter(from, to)).stream()
                .map(r -> new DistributionItem(r[0].toString(), r[0].toString(), ((Number) r[1]).longValue())).toList();
    }

    public List<DistributionItem> byDepartment(LocalDate from, LocalDate to) {
        AnalyticsFilter f = filter(from, to);
        List<DistributionItem> items = new java.util.ArrayList<>(repository.countByDepartment(f).stream()
                .map(r -> new DistributionItem(r[0].toString(), (String) r[1], ((Number) r[2]).longValue())).toList());
        if (f.departmentId() == null) {
            long unassigned = repository.countUnassigned(f);
            if (unassigned > 0) {
                items.add(new DistributionItem("unassigned", "Unassigned", unassigned));
            }
        }
        return items;
    }

    public ResolutionTimeResponse resolutionTime(LocalDate from, LocalDate to) {
        AnalyticsFilter f = filter(from, to);
        Object[] stats = repository.resolutionStats(f);
        long count = stats[3] == null ? 0 : ((Number) stats[3]).longValue();
        List<ResolutionTimeResponse.CategoryAverage> byCategory = repository.resolutionByCategory(f).stream()
                .map(r -> new ResolutionTimeResponse.CategoryAverage((String) r[0], ((Number) r[1]).longValue(),
                        hours(r[2]))).toList();
        return new ResolutionTimeResponse(count, hours(stats[0]), hours(stats[1]), hours(stats[2]), byCategory);
    }

    /** Created vs. resolved complaints per day/week/month. Defaults to the last 90 days. */
    public List<TrendPoint> trends(Granularity granularity, LocalDate from, LocalDate to) {
        LocalDate effectiveFrom = from != null ? from : LocalDate.now(clock).minusDays(90);
        AnalyticsFilter f = filter(effectiveFrom, to);
        Granularity g = granularity == null ? Granularity.DAY : granularity;

        Map<String, long[]> merged = new TreeMap<>();
        for (Object[] row : repository.createdPerPeriod(f, g)) {
            merged.computeIfAbsent((String) row[0], k -> new long[2])[0] = ((Number) row[1]).longValue();
        }
        for (Object[] row : repository.resolvedPerPeriod(f, g)) {
            merged.computeIfAbsent((String) row[0], k -> new long[2])[1] = ((Number) row[1]).longValue();
        }
        return merged.entrySet().stream()
                .map(e -> new TrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1])).toList();
    }

    public List<HotspotResponse> geoDistribution(LocalDate from, LocalDate to, Double cellSize, Integer limit) {
        AnalyticsFilter f = filter(from, to);
        ComplaintSearchCriteria criteria = new ComplaintSearchCriteria(null, null, null, f.departmentId(), null, null,
                null, f.from(), f.toExclusive(), null, null, null, null);
        return locationService.hotspots(criteria, cellSize, 1, limit == null ? 100 : limit);
    }

    private AnalyticsFilter filter(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("'from' must not be after 'to'");
        }
        AuthenticatedUser actor = currentUser.require();
        Long department = null;
        if (actor.isOfficer()) {
            department = actor.getDepartmentId() != null ? actor.getDepartmentId() : -1L;
        }
        return new AnalyticsFilter(
                from == null ? null : from.atStartOfDay().toInstant(ZoneOffset.UTC),
                to == null ? null : to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC),
                department);
    }

    private static double hours(Object seconds) {
        return seconds == null ? 0.0 : Math.round(((Number) seconds).doubleValue() / SECONDS_PER_HOUR * 100.0) / 100.0;
    }
}
