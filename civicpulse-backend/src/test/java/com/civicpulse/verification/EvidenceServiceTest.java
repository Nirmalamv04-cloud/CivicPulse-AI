package com.civicpulse.verification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.storage.FileStorageService;
import com.civicpulse.common.storage.StoredFile;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.department.entity.Department;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.service.UserService;
import com.civicpulse.verification.dto.EvidenceResponse;
import com.civicpulse.verification.entity.ComplaintEvidence;
import com.civicpulse.verification.repository.ComplaintEvidenceRepository;
import com.civicpulse.verification.service.EvidenceService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EvidenceServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    @Mock private ComplaintEvidenceRepository evidenceRepository;
    @Mock private ComplaintService complaintService;
    @Mock private FileStorageService storage;
    @Mock private UserService userService;
    @Mock private CurrentUserProvider currentUser;

    private EvidenceService evidenceService;

    @BeforeEach
    void setUp() {
        evidenceService = new EvidenceService(evidenceRepository, complaintService, new ComplaintAccessPolicy(),
                storage, userService, currentUser, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Complaint complaintAssignedTo(Long departmentId, Long officerId) {
        Department dept = new Department();
        ReflectionTestUtils.setField(dept, "id", departmentId);
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", 100L);
        c.setStatus(ComplaintStatus.IN_PROGRESS);
        c.setCurrentDepartment(dept);
        if (officerId != null) {
            User assigned = new User();
            ReflectionTestUtils.setField(assigned, "id", officerId);
            c.setCurrentOfficer(assigned);
        }
        return c;
    }

    @Test
    void upload_whenAssignedToAnotherOfficerInSameDepartment_isForbidden() {
        AuthenticatedUser otherOfficer = new AuthenticatedUser(
                20L, "other@dept.test", "h", Role.DEPARTMENT_OFFICER, 5L, true);
        when(currentUser.require()).thenReturn(otherOfficer);
        when(complaintService.loadEntity(100L)).thenReturn(complaintAssignedTo(5L, 10L));

        MockMultipartFile file = new MockMultipartFile("file", "proof.jpg", "image/jpeg", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> evidenceService.upload(100L, file, "Fixed"))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("assigned to another officer");
    }

    @Test
    void upload_whenAssignedToCallingOfficer_succeeds() {
        AuthenticatedUser assignedOfficer = new AuthenticatedUser(
                10L, "assigned@dept.test", "h", Role.DEPARTMENT_OFFICER, 5L, true);
        User uploader = new User();
        ReflectionTestUtils.setField(uploader, "id", 10L);
        uploader.setFullName("Assigned Officer");

        when(currentUser.require()).thenReturn(assignedOfficer);
        when(complaintService.loadEntity(100L)).thenReturn(complaintAssignedTo(5L, 10L));
        when(userService.getReference(10L)).thenReturn(uploader);
        when(storage.store(any(), any())).thenReturn(new StoredFile("k", "proof.jpg", "image/jpeg", 3L));
        when(evidenceRepository.save(any(ComplaintEvidence.class))).thenAnswer(inv -> {
            ComplaintEvidence ev = inv.getArgument(0);
            ReflectionTestUtils.setField(ev, "id", 1L);
            return ev;
        });

        MockMultipartFile file = new MockMultipartFile("file", "proof.jpg", "image/jpeg", new byte[]{1, 2, 3});
        EvidenceResponse res = evidenceService.upload(100L, file, "Repaired");
        assertThat(res.id()).isEqualTo(1L);
        assertThat(res.originalName()).isEqualTo("proof.jpg");
    }
}
