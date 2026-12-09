package com.civicpulse.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.civicpulse.ai.client.AiServiceClient;
import com.civicpulse.ai.client.AiServiceException;
import com.civicpulse.ai.dto.AiClassificationRequest;
import com.civicpulse.ai.dto.AiClassificationResponse;
import com.civicpulse.ai.dto.AiDuplicateRequest;
import com.civicpulse.ai.dto.AiDuplicateResponse;
import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.ai.service.AiAnalysisService;
import com.civicpulse.ai.service.AiPredictionWriter;
import com.civicpulse.complaint.dto.ComplaintSnapshot;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.service.ComplaintQueryService;
import com.civicpulse.support.TestProperties;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiAnalysisServiceTest {

    @Mock private AiServiceClient client;
    @Mock private ComplaintQueryService complaintQueryService;
    @Mock private AiPredictionWriter writer;

    private final ComplaintSnapshot snapshot = new ComplaintSnapshot(1L, "Pothole on MG Road",
            "A deep pothole near the bus stop", 12.2958, 76.6394, Category.OTHER, Instant.parse("2026-11-20T08:00:00Z"));

    private AiAnalysisService service(boolean enabled) {
        return new AiAnalysisService(client, complaintQueryService, writer, TestProperties.create(enabled));
    }

    @BeforeEach
    void setUp() {
        // each test stubs only what it needs
    }

    @Test
    void whenAiServiceIsDown_aFallbackIsStored_andNothingIsInvented() {
        when(complaintQueryService.snapshot(1L)).thenReturn(snapshot);
        when(client.classify(any(AiClassificationRequest.class))).thenThrow(new AiServiceException("connection refused"));
        AiPredictionResponse fallback = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveFallback(eq(1L), eq(AiPredictionStatus.FALLBACK), anyString())).thenReturn(fallback);

        AiPredictionResponse result = service(true).analyze(1L);

        assertThat(result).isSameAs(fallback);
        verify(writer, never()).saveCompleted(any(), any(), any(), anySet());
    }

    @Test
    void whenAiIsDisabled_theServiceIsNeverCalled() {
        AiPredictionResponse fallback = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveFallback(eq(1L), eq(AiPredictionStatus.FALLBACK), eq("AI integration is disabled")))
                .thenReturn(fallback);

        service(false).analyze(1L);

        verifyNoInteractions(client);
    }

    @Test
    void unusableAiAnswer_isStoredAsFailed() {
        when(complaintQueryService.snapshot(1L)).thenReturn(snapshot);
        when(client.classify(any(AiClassificationRequest.class)))
                .thenReturn(new AiClassificationResponse("NOT_A_CATEGORY", "WHATEVER", null, 0.9, "v1"));
        AiPredictionResponse failed = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveFallback(eq(1L), eq(AiPredictionStatus.FAILED), anyString())).thenReturn(failed);

        assertThat(service(true).analyze(1L)).isSameAs(failed);
        verify(writer, never()).saveCompleted(any(), any(), any(), anySet());
    }

    @Test
    void successfulAnalysis_withNoNearbyComplaints_skipsDuplicateDetection() {
        when(complaintQueryService.snapshot(1L)).thenReturn(snapshot);
        AiClassificationResponse classification =
                new AiClassificationResponse("ROAD_DAMAGE", "HIGH", "ROADS", 0.93, "model-1.2");
        when(client.classify(any(AiClassificationRequest.class))).thenReturn(classification);
        when(complaintQueryService.nearbyCandidates(eq(1L), anyDouble(), anyInt(), anyInt())).thenReturn(List.of());
        AiPredictionResponse saved = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveCompleted(eq(1L), eq(classification), isNull(), eq(Set.of()))).thenReturn(saved);

        assertThat(service(true).analyze(1L)).isSameAs(saved);
        verify(client, never()).findDuplicates(any(AiDuplicateRequest.class));
    }

    @Test
    void duplicateDetectionFailure_doesNotLoseTheClassification() {
        when(complaintQueryService.snapshot(1L)).thenReturn(snapshot);
        AiClassificationResponse classification =
                new AiClassificationResponse("ROAD_DAMAGE", "HIGH", "ROADS", 0.93, "model-1.2");
        when(client.classify(any(AiClassificationRequest.class))).thenReturn(classification);
        ComplaintSnapshot neighbour = new ComplaintSnapshot(2L, "Pothole MG road", "Same pothole",
                12.2959, 76.6395, Category.ROAD_DAMAGE, Instant.parse("2026-11-19T08:00:00Z"));
        when(complaintQueryService.nearbyCandidates(eq(1L), anyDouble(), anyInt(), anyInt())).thenReturn(List.of(neighbour));
        when(client.findDuplicates(any(AiDuplicateRequest.class))).thenThrow(new AiServiceException("timeout"));
        AiPredictionResponse saved = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveCompleted(eq(1L), eq(classification), isNull(), eq(Set.of(2L)))).thenReturn(saved);

        assertThat(service(true).analyze(1L)).isSameAs(saved);
    }

    @Test
    void duplicatesReturnedByAi_arePassedToTheWriter() {
        when(complaintQueryService.snapshot(1L)).thenReturn(snapshot);
        AiClassificationResponse classification =
                new AiClassificationResponse("ROAD_DAMAGE", "HIGH", "ROADS", 0.93, "model-1.2");
        when(client.classify(any(AiClassificationRequest.class))).thenReturn(classification);
        ComplaintSnapshot neighbour = new ComplaintSnapshot(2L, "Pothole MG road", "Same pothole",
                12.2959, 76.6395, Category.ROAD_DAMAGE, Instant.parse("2026-11-19T08:00:00Z"));
        when(complaintQueryService.nearbyCandidates(eq(1L), anyDouble(), anyInt(), anyInt())).thenReturn(List.of(neighbour));
        AiDuplicateResponse duplicates = new AiDuplicateResponse(List.of(new AiDuplicateResponse.Match(2L, 0.91)));
        when(client.findDuplicates(any(AiDuplicateRequest.class))).thenReturn(duplicates);
        AiPredictionResponse saved = org.mockito.Mockito.mock(AiPredictionResponse.class);
        when(writer.saveCompleted(eq(1L), eq(classification), eq(duplicates), eq(Set.of(2L)))).thenReturn(saved);

        assertThat(service(true).analyze(1L)).isSameAs(saved);
    }

}
