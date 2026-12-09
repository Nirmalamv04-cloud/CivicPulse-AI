package com.civicpulse.complaint.repository;

import com.civicpulse.complaint.entity.ComplaintAttachment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintAttachmentRepository extends JpaRepository<ComplaintAttachment, Long> {

    List<ComplaintAttachment> findByComplaintIdOrderByIdAsc(Long complaintId);

    long countByComplaintId(Long complaintId);
}
