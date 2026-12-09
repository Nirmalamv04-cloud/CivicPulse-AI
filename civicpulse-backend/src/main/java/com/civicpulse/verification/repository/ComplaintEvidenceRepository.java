package com.civicpulse.verification.repository;

import com.civicpulse.verification.entity.ComplaintEvidence;
import com.civicpulse.verification.enums.EvidenceReviewStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintEvidenceRepository extends JpaRepository<ComplaintEvidence, Long> {

    @EntityGraph(attributePaths = {"uploadedBy", "reviewedBy"})
    List<ComplaintEvidence> findByComplaintIdOrderByIdAsc(Long complaintId);

    @EntityGraph(attributePaths = {"uploadedBy", "reviewedBy"})
    List<ComplaintEvidence> findByComplaintIdAndReviewStatusOrderByIdAsc(Long complaintId, EvidenceReviewStatus status);

    @EntityGraph(attributePaths = {"uploadedBy", "reviewedBy"})
    Optional<ComplaintEvidence> findByIdAndComplaintId(Long id, Long complaintId);

    long countByComplaintId(Long complaintId);

    long countByComplaintIdAndReviewStatusNot(Long complaintId, EvidenceReviewStatus excludedStatus);

    long countByComplaintIdAndReviewStatusNotAndCreatedAtGreaterThanEqual(
            Long complaintId, EvidenceReviewStatus excludedStatus, Instant createdAt);
}
