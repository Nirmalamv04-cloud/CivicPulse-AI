package com.civicpulse.complaint.event;

/** Published (inside the creating transaction) when a complaint is submitted. The AI module reacts after commit. */
public record ComplaintCreatedEvent(Long complaintId) {
}
