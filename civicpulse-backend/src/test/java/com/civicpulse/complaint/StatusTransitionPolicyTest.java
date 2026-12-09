package com.civicpulse.complaint;

import static org.assertj.core.api.Assertions.assertThat;

import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.lifecycle.StatusTransitionPolicy;
import com.civicpulse.user.entity.Role;
import org.junit.jupiter.api.Test;

class StatusTransitionPolicyTest {

    private final StatusTransitionPolicy policy = new StatusTransitionPolicy();

    @Test
    void happyPath_isAllowedStepByStep() {
        assertThat(policy.isAllowed(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW)).isTrue();
        assertThat(policy.isAllowed(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.ASSIGNED)).isTrue();
        assertThat(policy.isAllowed(ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS)).isTrue();
        assertThat(policy.isAllowed(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED)).isTrue();
        assertThat(policy.isAllowed(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)).isTrue();
    }

    @Test
    void skippingSteps_isNotAllowed() {
        assertThat(policy.isAllowed(ComplaintStatus.SUBMITTED, ComplaintStatus.RESOLVED)).isFalse();
        assertThat(policy.isAllowed(ComplaintStatus.SUBMITTED, ComplaintStatus.IN_PROGRESS)).isFalse();
        assertThat(policy.isAllowed(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.CLOSED)).isFalse();
    }

    @Test
    void closed_canOnlyBeReopened() {
        assertThat(policy.allowedNext(ComplaintStatus.CLOSED)).containsExactly(ComplaintStatus.REOPENED);
    }

    @Test
    void rejected_canOnlyBeReopenedByAdmin() {
        assertThat(policy.allowedNext(ComplaintStatus.REJECTED)).containsExactly(ComplaintStatus.REOPENED);
        assertThat(policy.allowedRoles(ComplaintStatus.REJECTED, ComplaintStatus.REOPENED)).containsExactly(Role.ADMIN);
    }

    @Test
    void citizen_mayOnlyWithdrawEarlyAndConfirmResolution() {
        assertThat(policy.allowedRoles(ComplaintStatus.SUBMITTED, ComplaintStatus.REJECTED)).contains(Role.CITIZEN);
        assertThat(policy.allowedRoles(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED)).contains(Role.CITIZEN);
        assertThat(policy.allowedRoles(ComplaintStatus.ASSIGNED, ComplaintStatus.REJECTED)).doesNotContain(Role.CITIZEN);
        assertThat(policy.allowedRoles(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)).contains(Role.CITIZEN);
        assertThat(policy.allowedRoles(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW)).doesNotContain(Role.CITIZEN);
    }

    @Test
    void officers_canWorkButNotReview() {
        assertThat(policy.allowedRoles(ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS)).contains(Role.DEPARTMENT_OFFICER);
        assertThat(policy.allowedRoles(ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED)).contains(Role.DEPARTMENT_OFFICER);
        assertThat(policy.allowedRoles(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW)).doesNotContain(Role.DEPARTMENT_OFFICER);
    }

    @Test
    void everyStatusHasADefinedOutcome() {
        for (ComplaintStatus status : ComplaintStatus.values()) {
            assertThat(policy.allowedNext(status)).as("next statuses of %s", status).isNotEmpty();
        }
    }
}
