package com.civicpulse.verification;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.verification.enums.EvidenceReviewStatus;
import com.civicpulse.verification.guard.EvidenceRequiredGuard;
import com.civicpulse.verification.repository.ComplaintEvidenceRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EvidenceRequiredGuardTest {

    @Mock private ComplaintEvidenceRepository evidenceRepository;
    @Mock private ComplaintStatusHistoryRepository historyRepository;

    private EvidenceRequiredGuard guard;

    private final AuthenticatedUser officer =
            new AuthenticatedUser(9L, "officer@x.test", "h", Role.DEPARTMENT_OFFICER, 10L, true);
    private final AuthenticatedUser admin =
            new AuthenticatedUser(1L, "admin@x.test", "h", Role.ADMIN, null, true);

    @BeforeEach
    void setUp() {
        guard = new EvidenceRequiredGuard(evidenceRepository, historyRepository);
    }

    private Complaint complaint(Long id) {
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    @Test
    void officerResolve_withOnlyRejectedEvidence_isBlocked() {
        Complaint c = complaint(42L);
        when(historyRepository.findFirstByComplaintIdAndNewStatusOrderByChangedAtDescIdDesc(42L, ComplaintStatus.REOPENED))
                .thenReturn(Optional.empty());
        when(evidenceRepository.countByComplaintIdAndReviewStatusNot(42L, EvidenceReviewStatus.REJECTED))
                .thenReturn(0L);

        assertThatThrownBy(() -> guard.check(c, ComplaintStatus.RESOLVED, officer))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("non-rejected resolution evidence");
    }

    @Test
    void officerResolve_withPendingOrApprovedEvidence_isAllowed() {
        Complaint c = complaint(42L);
        when(historyRepository.findFirstByComplaintIdAndNewStatusOrderByChangedAtDescIdDesc(42L, ComplaintStatus.REOPENED))
                .thenReturn(Optional.empty());
        when(evidenceRepository.countByComplaintIdAndReviewStatusNot(42L, EvidenceReviewStatus.REJECTED))
                .thenReturn(1L);

        assertThatNoException().isThrownBy(() -> guard.check(c, ComplaintStatus.RESOLVED, officer));
    }

    @Test
    void reopenedComplaint_requiresEvidenceUploadedAfterReopen() {
        Complaint c = complaint(77L);
        Instant reopenedAt = Instant.parse("2026-11-28T10:00:00Z");
        ComplaintStatusHistory reopenEntry = new ComplaintStatusHistory(
                c, ComplaintStatus.RESOLVED, ComplaintStatus.REOPENED, new User(), reopenedAt, "Still broken");
        when(historyRepository.findFirstByComplaintIdAndNewStatusOrderByChangedAtDescIdDesc(77L, ComplaintStatus.REOPENED))
                .thenReturn(Optional.of(reopenEntry));
        when(evidenceRepository.countByComplaintIdAndReviewStatusNotAndCreatedAtGreaterThanEqual(
                77L, EvidenceReviewStatus.REJECTED, reopenedAt)).thenReturn(0L);

        assertThatThrownBy(() -> guard.check(c, ComplaintStatus.RESOLVED, officer))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void adminResolve_bypassesEvidenceGuard() {
        Complaint c = complaint(42L);
        assertThatNoException().isThrownBy(() -> guard.check(c, ComplaintStatus.RESOLVED, admin));
        verifyNoInteractions(evidenceRepository, historyRepository);
    }
}
