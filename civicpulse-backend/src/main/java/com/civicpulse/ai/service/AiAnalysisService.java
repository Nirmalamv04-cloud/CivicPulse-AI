package com.civicpulse.ai.service;

import com.civicpulse.ai.client.AiServiceClient;
import com.civicpulse.ai.client.AiServiceException;
import com.civicpulse.ai.dto.AiClassificationRequest;
import com.civicpulse.ai.dto.AiClassificationResponse;
import com.civicpulse.ai.dto.AiComplaintPayload;
import com.civicpulse.ai.dto.AiDuplicateRequest;
import com.civicpulse.ai.dto.AiDuplicateResponse;
import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.complaint.dto.ComplaintSnapshot;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.complaint.service.ComplaintQueryService;
import com.civicpulse.config.CivicPulseProperties;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Orchestrates one analysis: read data (short tx) -> call AI over HTTP (no tx) -> persist (short tx).
 * If the AI service is disabled, down or returns nonsense, a FALLBACK/FAILED prediction is stored and the
 * complaint simply stays in the manual-review queue. No predictions are ever invented.
 */
@Service
public class AiAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisService.class);

    private final AiServiceClient client;
    private final ComplaintQueryService complaintQueryService;
    private final AiPredictionWriter writer;
    private final CivicPulseProperties.Ai settings;

    public AiAnalysisService(AiServiceClient client, ComplaintQueryService complaintQueryService,
                             AiPredictionWriter writer, CivicPulseProperties properties) {
        this.client = client;
        this.complaintQueryService = complaintQueryService;
        this.writer = writer;
        this.settings = properties.ai();
    }

    public AiPredictionResponse analyze(Long complaintId) {
        if (!settings.enabled()) {
            return writer.saveFallback(complaintId, AiPredictionStatus.FALLBACK, "AI integration is disabled");
        }

        ComplaintSnapshot snapshot = complaintQueryService.snapshot(complaintId);
        AiClassificationResponse classification;
        try {
            classification = client.classify(new AiClassificationRequest(snapshot.id(), snapshot.title(),
                    snapshot.description(), snapshot.latitude(), snapshot.longitude()));
        } catch (AiServiceException ex) {
            return writer.saveFallback(complaintId, AiPredictionStatus.FALLBACK, ex.getMessage());
        }

        if (Category.fromAi(classification.category()) == null && Priority.fromAi(classification.priority()) == null) {
            return writer.saveFallback(complaintId, AiPredictionStatus.FAILED,
                    "AI service returned no usable category or priority");
        }

        List<ComplaintSnapshot> candidates = complaintQueryService.nearbyCandidates(complaintId,
                settings.duplicateRadiusMeters(), settings.duplicateLookbackDays(), settings.duplicateMaxCandidates());
        AiDuplicateResponse duplicates = null;
        Set<Long> candidateIds = new HashSet<>();
        if (!candidates.isEmpty()) {
            candidates.forEach(c -> candidateIds.add(c.id()));
            try {
                duplicates = client.findDuplicates(new AiDuplicateRequest(payload(snapshot),
                        candidates.stream().map(AiAnalysisService::payload).toList()));
            } catch (AiServiceException ex) {
                // Classification is still valuable; just skip duplicate detection this time.
                log.warn("Duplicate detection skipped for complaint {}: {}", complaintId, ex.getMessage());
            }
        }
        return writer.saveCompleted(complaintId, classification, duplicates, candidateIds);
    }

    private static AiComplaintPayload payload(ComplaintSnapshot s) {
        return new AiComplaintPayload(s.id(), s.title(), s.description(), s.latitude(), s.longitude(),
                s.createdAt() == null ? null : s.createdAt().toString());
    }
}
