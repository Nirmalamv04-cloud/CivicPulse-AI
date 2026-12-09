package com.civicpulse.ai.repository;

import com.civicpulse.ai.entity.ComplaintDuplicateLink;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintDuplicateLinkRepository extends JpaRepository<ComplaintDuplicateLink, Long> {

    @EntityGraph(attributePaths = "candidateComplaint")
    List<ComplaintDuplicateLink> findByComplaintIdOrderBySimilarityScoreDesc(Long complaintId);

    @EntityGraph(attributePaths = "candidateComplaint")
    Optional<ComplaintDuplicateLink> findByIdAndComplaintId(Long id, Long complaintId);

    boolean existsByComplaintIdAndCandidateComplaintId(Long complaintId, Long candidateComplaintId);
}
