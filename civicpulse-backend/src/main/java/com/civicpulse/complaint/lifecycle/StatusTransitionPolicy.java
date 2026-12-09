package com.civicpulse.complaint.lifecycle;

import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.user.entity.Role;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * The single source of truth for which status changes exist and which roles may perform them.
 * (Ownership / department checks are applied on top by ComplaintLifecycleService.)
 */
@Component
public class StatusTransitionPolicy {

    private final Map<ComplaintStatus, Map<ComplaintStatus, Set<Role>>> rules = new EnumMap<>(ComplaintStatus.class);

    public StatusTransitionPolicy() {
        allow(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW, Role.ADMIN);
        allow(ComplaintStatus.SUBMITTED, ComplaintStatus.REJECTED, Role.ADMIN, Role.CITIZEN);

        allow(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.ASSIGNED, Role.ADMIN);
        allow(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED, Role.ADMIN, Role.CITIZEN);

        allow(ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, Role.ADMIN, Role.DEPARTMENT_OFFICER);
        allow(ComplaintStatus.ASSIGNED, ComplaintStatus.REJECTED, Role.ADMIN);

        allow(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED, Role.ADMIN, Role.DEPARTMENT_OFFICER);
        allow(ComplaintStatus.IN_PROGRESS, ComplaintStatus.ASSIGNED, Role.ADMIN, Role.DEPARTMENT_OFFICER);

        allow(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED, Role.ADMIN, Role.CITIZEN);
        allow(ComplaintStatus.RESOLVED, ComplaintStatus.REOPENED, Role.ADMIN, Role.CITIZEN);

        allow(ComplaintStatus.CLOSED, ComplaintStatus.REOPENED, Role.ADMIN, Role.CITIZEN);

        allow(ComplaintStatus.REJECTED, ComplaintStatus.REOPENED, Role.ADMIN);

        allow(ComplaintStatus.REOPENED, ComplaintStatus.UNDER_REVIEW, Role.ADMIN);
        allow(ComplaintStatus.REOPENED, ComplaintStatus.ASSIGNED, Role.ADMIN);
    }

    private void allow(ComplaintStatus from, ComplaintStatus to, Role... roles) {
        rules.computeIfAbsent(from, k -> new EnumMap<>(ComplaintStatus.class))
                .put(to, EnumSet.of(roles[0], roles));
    }

    public boolean isAllowed(ComplaintStatus from, ComplaintStatus to) {
        return rules.getOrDefault(from, Map.of()).containsKey(to);
    }

    public Set<Role> allowedRoles(ComplaintStatus from, ComplaintStatus to) {
        return rules.getOrDefault(from, Map.of()).getOrDefault(to, Set.of());
    }

    public Set<ComplaintStatus> allowedNext(ComplaintStatus from) {
        Map<ComplaintStatus, Set<Role>> next = rules.get(from);
        return next == null || next.isEmpty() ? EnumSet.noneOf(ComplaintStatus.class)
                : EnumSet.copyOf(next.keySet());
    }
}
