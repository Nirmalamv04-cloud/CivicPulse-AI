package com.civicpulse.complaint.repository;

import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {

    @EntityGraph(attributePaths = {"citizen", "currentDepartment", "currentOfficer"})
    Optional<Complaint> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = {"citizen", "currentDepartment", "currentOfficer"})
    Page<Complaint> findAll(Specification<Complaint> spec, Pageable pageable);

    @Query("""
            select c from Complaint c
            where c.id <> :excludeId
              and c.latitude between :minLat and :maxLat
              and c.longitude between :minLng and :maxLng
              and c.createdAt >= :since
              and c.status not in :excludedStatuses
            order by c.createdAt desc
            """)
    List<Complaint> findDuplicateCandidates(@Param("excludeId") Long excludeId,
                                            @Param("minLat") BigDecimal minLat,
                                            @Param("maxLat") BigDecimal maxLat,
                                            @Param("minLng") BigDecimal minLng,
                                            @Param("maxLng") BigDecimal maxLng,
                                            @Param("since") Instant since,
                                            @Param("excludedStatuses") Collection<ComplaintStatus> excludedStatuses,
                                            Pageable pageable);

    /** Complaint counts per status for one department (department workload). */
    @Query("""
            select c.status, count(c) from Complaint c
            where c.currentDepartment.id = :departmentId
            group by c.status
            """)
    List<Object[]> countByStatusForDepartment(@Param("departmentId") Long departmentId);

    /** Open complaints per officer for one department. */
    @Query("""
            select o.id, o.fullName, count(c) from Complaint c join c.currentOfficer o
            where c.currentDepartment.id = :departmentId
              and c.status in :openStatuses
            group by o.id, o.fullName
            order by count(c) desc
            """)
    List<Object[]> countOpenPerOfficer(@Param("departmentId") Long departmentId,
                                       @Param("openStatuses") Collection<ComplaintStatus> openStatuses);
}
