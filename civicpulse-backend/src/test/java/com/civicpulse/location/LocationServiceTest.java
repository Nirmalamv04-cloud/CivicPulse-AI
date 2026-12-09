package com.civicpulse.location;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.location.dto.LocationFilterRequest;
import com.civicpulse.location.repository.HotspotQueryRepository;
import com.civicpulse.location.service.LocationService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.support.TestProperties;
import com.civicpulse.user.entity.Role;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock private ComplaintRepository complaintRepository;
    @Mock private HotspotQueryRepository hotspotRepository;
    @Mock private CurrentUserProvider currentUser;

    private LocationService locationService;

    @BeforeEach
    void setUp() {
        locationService = new LocationService(complaintRepository, hotspotRepository, currentUser,
                TestProperties.create());
        when(currentUser.require()).thenReturn(
                new AuthenticatedUser(1L, "admin@x.test", "h", Role.ADMIN, null, true));
        when(complaintRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void markers_whenStatusOmitted_excludesRejectedByDefault() {
        LocationFilterRequest request = new LocationFilterRequest(
                null, null, null, null, null, null, null, null, null, null, null, null, null);

        locationService.markers(request);

        ArgumentCaptor<Specification<Complaint>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(complaintRepository).findAll(specCaptor.capture(), any(Pageable.class));

        Root<Complaint> root = mock(Root.class);
        Path<Object> statusPath = mock(Path.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        when(root.get("status")).thenReturn(statusPath);
        when(statusPath.in(any(Collection.class))).thenReturn(mock(Predicate.class));

        specCaptor.getValue().toPredicate(root, query, cb);

        ArgumentCaptor<Collection> statusesCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(statusPath).in(statusesCaptor.capture());
        assertThat(statusesCaptor.getValue()).doesNotContain(ComplaintStatus.REJECTED);
        assertThat(statusesCaptor.getValue()).contains(ComplaintStatus.SUBMITTED, ComplaintStatus.RESOLVED);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void markers_whenStatusExplicitlyRequested_preservesRequestedStatus() {
        LocationFilterRequest request = new LocationFilterRequest(
                null, null, null, null, List.of(ComplaintStatus.REJECTED),
                null, null, null, null, null, null, null, null);

        locationService.markers(request);

        ArgumentCaptor<Specification<Complaint>> specCaptor = ArgumentCaptor.forClass(Specification.class);
        verify(complaintRepository).findAll(specCaptor.capture(), any(Pageable.class));

        Root<Complaint> root = mock(Root.class);
        Path<Object> statusPath = mock(Path.class);
        when(root.get("status")).thenReturn(statusPath);
        when(statusPath.in(any(Collection.class))).thenReturn(mock(Predicate.class));

        specCaptor.getValue().toPredicate(root, mock(CriteriaQuery.class), mock(CriteriaBuilder.class));

        ArgumentCaptor<Collection> statusesCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(statusPath).in(statusesCaptor.capture());
        assertThat(statusesCaptor.getValue()).containsExactly(ComplaintStatus.REJECTED);
    }
}
