package com.civicpulse.assignment.service;

import com.civicpulse.assignment.dto.WorkloadResponse;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.department.entity.Department;
import com.civicpulse.department.service.DepartmentService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentWorkloadService {

    private final ComplaintRepository complaintRepository;
    private final DepartmentService departmentService;
    private final CurrentUserProvider currentUser;

    public DepartmentWorkloadService(ComplaintRepository complaintRepository, DepartmentService departmentService,
                                     CurrentUserProvider currentUser) {
        this.complaintRepository = complaintRepository;
        this.departmentService = departmentService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public WorkloadResponse workload(Long departmentId) {
        AuthenticatedUser actor = currentUser.require();
        if (!actor.isAdmin() && !(actor.isOfficer() && departmentId.equals(actor.getDepartmentId()))) {
            throw new ForbiddenOperationException("You can only view the workload of your own department");
        }
        Department department = departmentService.getEntity(departmentId);

        Map<ComplaintStatus, Long> byStatus = new EnumMap<>(ComplaintStatus.class);
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s, 0L);
        }
        long total = 0;
        long open = 0;
        for (Object[] row : complaintRepository.countByStatusForDepartment(departmentId)) {
            ComplaintStatus status = (ComplaintStatus) row[0];
            long count = ((Number) row[1]).longValue();
            byStatus.put(status, count);
            total += count;
            if (status.isOpen()) {
                open += count;
            }
        }

        List<WorkloadResponse.OfficerWorkload> officers =
                complaintRepository.countOpenPerOfficer(departmentId, ComplaintStatus.OPEN).stream()
                        .map(r -> new WorkloadResponse.OfficerWorkload(
                                ((Number) r[0]).longValue(), (String) r[1], ((Number) r[2]).longValue()))
                        .toList();

        return new WorkloadResponse(departmentId, department.getName(), total, open, byStatus, officers);
    }
}
