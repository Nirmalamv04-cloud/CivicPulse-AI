package com.civicpulse.verification.guard;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.lifecycle.StatusTransitionGuard;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.verification.enums.EvidenceReviewStatus;
import com.civicpulse.verification.repository.ComplaintEvidenceRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Officers must upload non-rejected resolution evidence (from the current resolution cycle if reopened)
 * before marking a complaint RESOLVED (administrators may override).
 */
@Component
public class EvidenceRequiredGuard implements StatusTransitionGuard {

    private final ComplaintEvidenceRepository evidenceRepository;
    private final ComplaintStatusHistoryRepository historyRepository;

    public EvidenceRequiredGuard(ComplaintEvidenceRepository evidenceRepository,
                                 ComplaintStatusHistoryRepository historyRepository) {
        this.evidenceRepository = evidenceRepository;
        this.historyRepository = historyRepository;
    }

    @Override
    public void check(Complaint complaint, ComplaintStatus target, AuthenticatedUser actor) {
        if (target != ComplaintStatus.RESOLVED || actor.isAdmin()) {
            return;
        }
        Optional<ComplaintStatusHistory> lastReopen = historyRepository
                .findFirstByComplaintIdAndNewStatusOrderByChangedAtDescIdDesc(
                        complaint.getId(), ComplaintStatus.REOPENED);
        long validCount = lastReopen.isPresent()
                ? evidenceRepository.countByComplaintIdAndReviewStatusNotAndCreatedAtGreaterThanEqual(
                        complaint.getId(), EvidenceReviewStatus.REJECTED, lastReopen.get().getChangedAt())
                : evidenceRepository.countByComplaintIdAndReviewStatusNot(
                        complaint.getId(), EvidenceReviewStatus.REJECTED);

        if (validCount == 0) {
            throw new BusinessRuleException("Upload at least one piece of non-rejected resolution evidence "
                    + "before resolving this complaint");
        }
    }
}
