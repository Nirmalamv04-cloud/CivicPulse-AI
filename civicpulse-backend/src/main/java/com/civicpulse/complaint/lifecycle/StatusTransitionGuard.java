package com.civicpulse.complaint.lifecycle;

import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.security.AuthenticatedUser;

/**
 * Extension point: other modules (e.g. verification) can veto a transition by throwing a
 * BusinessRuleException, without the complaint module depending on them.
 */
public interface StatusTransitionGuard {

    void check(Complaint complaint, ComplaintStatus target, AuthenticatedUser actor);
}
