package com.civicpulse.ai.repository;

import com.civicpulse.ai.entity.AiPrediction;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiPredictionRepository extends JpaRepository<AiPrediction, Long> {

    @EntityGraph(attributePaths = {"recommendedDepartment", "correctedDepartment"})
    Optional<AiPrediction> findFirstByComplaintIdOrderByIdDesc(Long complaintId);
}
