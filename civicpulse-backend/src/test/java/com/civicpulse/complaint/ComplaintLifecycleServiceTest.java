package com.civicpulse.complaint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.complaint.lifecycle.StatusTransitionPolicy;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import com.civicpulse.department.entity.Department;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.support.TestProperties;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ComplaintLifecycleServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-21T10:00:00Z");

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintStatusHistoryRepository historyRepository;
    @Mock private CurrentUserProvider currentUser;
    @Mock private UserService userService;

    private ComplaintLifecycleService service;

    private final AuthenticatedUser admin = new AuthenticatedUser(1L, "admin@x.test", "h", Role.ADMIN, null, true);
    private final AuthenticatedUser owner = new AuthenticatedUser(2L, "owner@x.test", "h", Role.CITIZEN, null, true);
    private final AuthenticatedUser stranger = new AuthenticatedUser(3L, "other@x.test", "h", Role.CITIZEN, null, true);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new ComplaintLifecycleService(complaintRepository, historyRepository, new StatusTransitionPolicy(),
                new ComplaintAccessPolicy(), List.of(), currentUser, userService, TestProperties.create(), clock);
        lenient().when(historyRepository.save(any(ComplaintStatusHistory.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        lenient().when(userService.getReference(any())).thenReturn(new User());
    }

    private Complaint complaint(ComplaintStatus status, Long departmentId) {
        User citizen = new User();
        ReflectionTestUtils.setField(citizen, "id", 2L);
        Complaint c = new Complaint();
        c.setCitizen(citizen);
        c.setStatus(status);
        c.setPriority(Priority.MEDIUM);
        if (departmentId != null) {
            Department d = new Department();
            ReflectionTestUtils.setField(d, "id", departmentId);
            c.setCurrentDepartment(d);
        }
        return c;
    }

    @Test
    void admin_movesSubmittedToUnderReview_andHistoryIsWritten() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);

        service.transition(c, ComplaintStatus.UNDER_REVIEW, admin, null);

        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.UNDER_REVIEW);
        ArgumentCaptor<ComplaintStatusHistory> captor = ArgumentCaptor.forClass(ComplaintStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getPreviousStatus()).isEqualTo(ComplaintStatus.SUBMITTED);
        assertThat(captor.getValue().getNewStatus()).isEqualTo(ComplaintStatus.UNDER_REVIEW);
        assertThat(captor.getValue().getChangedAt()).isEqualTo(NOW);
    }

    @Test
    void invalidTransition_isRejected() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);

        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.RESOLVED, admin, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("cannot move from SUBMITTED to RESOLVED");
        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.SUBMITTED);
    }

    @Test
    void sameStatus_isRejected() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);
        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.SUBMITTED, admin, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejection_requiresRemarks() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);
        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.REJECTED, admin, "  "))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Remarks are required");
    }

    @Test
    void citizen_cannotChangeSomeoneElsesComplaint() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);
        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.REJECTED, stranger, "withdraw"))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void citizen_cannotPerformStaffTransitions() {
        Complaint c = complaint(ComplaintStatus.SUBMITTED, null);
        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.UNDER_REVIEW, owner, null))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void officer_ofAnotherDepartment_isForbidden() {
        Complaint c = complaint(ComplaintStatus.ASSIGNED, 10L);
        AuthenticatedUser officer = new AuthenticatedUser(9L, "o@x.test", "h", Role.DEPARTMENT_OFFICER, 99L, true);

        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.IN_PROGRESS, officer, null))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("not assigned to your department");
    }

    @Test
    void officer_ofTheRightDepartment_canResolve_andResolvedAtIsSet() {
        Complaint c = complaint(ComplaintStatus.IN_PROGRESS, 10L);
        AuthenticatedUser officer = new AuthenticatedUser(9L, "o@x.test", "h", Role.DEPARTMENT_OFFICER, 10L, true);

        service.transition(c, ComplaintStatus.RESOLVED, officer, "Pothole filled");

        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.RESOLVED);
        assertThat(c.getResolvedAt()).isEqualTo(NOW);
    }

    @Test
    void closing_setsClosedAt() {
        Complaint c = complaint(ComplaintStatus.RESOLVED, null);
        service.transition(c, ComplaintStatus.CLOSED, owner, null);
        assertThat(c.getClosedAt()).isEqualTo(NOW);
    }

    @Test
    void reopening_incrementsCounterAndClearsTimestamps() {
        Complaint c = complaint(ComplaintStatus.CLOSED, null);
        c.setClosedAt(NOW.minus(Duration.ofDays(2)));
        c.setResolvedAt(NOW.minus(Duration.ofDays(3)));

        service.transition(c, ComplaintStatus.REOPENED, owner, "Pothole is back");

        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.REOPENED);
        assertThat(c.getReopenCount()).isEqualTo(1);
        assertThat(c.getClosedAt()).isNull();
        assertThat(c.getResolvedAt()).isNull();
    }

    @Test
    void citizen_cannotReopenAfterTheWindowExpired() {
        Complaint c = complaint(ComplaintStatus.CLOSED, null);
        c.setClosedAt(NOW.minus(Duration.ofDays(20)));

        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.REOPENED, owner, "again"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("window");
    }

    @Test
    void admin_canReopenAfterTheWindowExpired() {
        Complaint c = complaint(ComplaintStatus.CLOSED, null);
        c.setClosedAt(NOW.minus(Duration.ofDays(60)));

        service.transition(c, ComplaintStatus.REOPENED, admin, "Escalated by councillor");

        assertThat(c.getStatus()).isEqualTo(ComplaintStatus.REOPENED);
    }

    @Test
    void citizen_cannotExceedMaximumReopens() {
        Complaint c = complaint(ComplaintStatus.RESOLVED, null);
        c.setReopenCount(3);

        assertThatThrownBy(() -> service.transition(c, ComplaintStatus.REOPENED, owner, "again"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("maximum");
    }
}
