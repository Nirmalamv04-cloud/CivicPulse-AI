package com.civicpulse.complaint.service;

import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.security.AuthenticatedUser;
import org.springframework.stereotype.Component;

/**
 * Central ownership / visibility rules:
 * ADMIN sees everything; a CITIZEN only their own complaints; an OFFICER only complaints currently
 * assigned to their department.
 */
@Component
public class ComplaintAccessPolicy {

    public boolean canView(AuthenticatedUser user, Complaint complaint) {
        if (user.isAdmin()) {
            return true;
        }
        if (user.isCitizen()) {
            return isOwner(user, complaint);
        }
        if (user.isOfficer()) {
            Long departmentId = complaint.departmentId();
            return departmentId != null && departmentId.equals(user.getDepartmentId());
        }
        return false;
    }

    public void assertCanView(AuthenticatedUser user, Complaint complaint) {
        if (!canView(user, complaint)) {
            throw new ForbiddenOperationException("You do not have access to this complaint");
        }
    }

    public boolean isOwner(AuthenticatedUser user, Complaint complaint) {
        return complaint.getCitizen() != null && complaint.getCitizen().getId().equals(user.getId());
    }

    public void assertOwner(AuthenticatedUser user, Complaint complaint) {
        if (!user.isCitizen() || !isOwner(user, complaint)) {
            throw new ForbiddenOperationException("Only the citizen who submitted this complaint can do this");
        }
    }
}
