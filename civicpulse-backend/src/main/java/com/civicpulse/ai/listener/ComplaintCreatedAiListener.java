package com.civicpulse.ai.listener;

import com.civicpulse.ai.service.AiAnalysisService;
import com.civicpulse.complaint.event.ComplaintCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs AI analysis in the background after the complaint's transaction has committed. */
@Component
public class ComplaintCreatedAiListener {

    private static final Logger log = LoggerFactory.getLogger(ComplaintCreatedAiListener.class);

    private final AiAnalysisService analysisService;

    public ComplaintCreatedAiListener(AiAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @Async("aiTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onComplaintCreated(ComplaintCreatedEvent event) {
        try {
            analysisService.analyze(event.complaintId());
        } catch (Exception ex) {
            log.error("AI analysis failed for complaint {}", event.complaintId(), ex);
        }
    }
}
