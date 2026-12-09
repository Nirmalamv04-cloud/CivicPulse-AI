package com.civicpulse.verification.repository;

import com.civicpulse.verification.entity.ComplaintFeedback;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintFeedbackRepository extends JpaRepository<ComplaintFeedback, Long> {

    Optional<ComplaintFeedback> findByComplaintId(Long complaintId);
}
