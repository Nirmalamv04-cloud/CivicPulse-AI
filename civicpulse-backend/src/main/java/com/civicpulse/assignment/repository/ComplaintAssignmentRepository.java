package com.civicpulse.assignment.repository;

import com.civicpulse.assignment.entity.ComplaintAssignment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintAssignmentRepository extends JpaRepository<ComplaintAssignment, Long> {

    Optional<ComplaintAssignment> findByComplaintIdAndActiveTrue(Long complaintId);

    @EntityGraph(attributePaths = {"department", "officer", "assignedBy"})
    List<ComplaintAssignment> findByComplaintIdOrderByAssignedAtDescIdDesc(Long complaintId);
}
