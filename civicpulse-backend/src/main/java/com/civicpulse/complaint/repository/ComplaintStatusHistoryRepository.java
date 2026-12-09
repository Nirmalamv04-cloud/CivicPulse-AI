package com.civicpulse.complaint.repository;

import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintStatusHistoryRepository extends JpaRepository<ComplaintStatusHistory, Long> {

    @EntityGraph(attributePaths = "changedBy")
    List<ComplaintStatusHistory> findByComplaintIdOrderByChangedAtAscIdAsc(Long complaintId);

    Optional<ComplaintStatusHistory> findFirstByComplaintIdAndNewStatusOrderByChangedAtDescIdDesc(
            Long complaintId, ComplaintStatus newStatus);
}
