package com.civicpulse.complaint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintAttachmentService;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.support.TestProperties;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ComplaintClassificationAutoApplyTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private ComplaintStatusHistoryRepository historyRepository;
    @Mock private ComplaintAttachmentService attachmentService;
    @Mock private ComplaintLifecycleService lifecycleService;
    @Mock private CurrentUserProvider currentUser;
    @Mock private UserService userService;
    @Mock private ApplicationEventPublisher events;

    private ComplaintService complaintService;

    @BeforeEach
    void setUp() {
        complaintService = new ComplaintService(
                complaintRepository, historyRepository, attachmentService, lifecycleService,
                new ComplaintAccessPolicy(), currentUser, userService, events,
                TestProperties.create(), Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void autoApply_doesNotOverwriteManualNonDefaultPriority() {
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", 15L);
        c.setCategory(Category.OTHER);
        c.setPriority(Priority.CRITICAL);
        when(complaintRepository.findWithDetailsById(15L)).thenReturn(Optional.of(c));

        complaintService.applyClassification(15L, Category.ROAD_DAMAGE, Priority.LOW, false);

        assertThat(c.getCategory()).isEqualTo(Category.ROAD_DAMAGE);
        assertThat(c.getPriority()).isEqualTo(Priority.CRITICAL);
    }

    @Test
    void adminReview_overwritesExistingCategoryAndPriority() {
        Complaint c = new Complaint();
        ReflectionTestUtils.setField(c, "id", 15L);
        c.setCategory(Category.OTHER);
        c.setPriority(Priority.CRITICAL);
        when(complaintRepository.findWithDetailsById(15L)).thenReturn(Optional.of(c));

        complaintService.applyClassification(15L, Category.DRAINAGE, Priority.HIGH, true);

        assertThat(c.getCategory()).isEqualTo(Category.DRAINAGE);
        assertThat(c.getPriority()).isEqualTo(Priority.HIGH);
    }
}
