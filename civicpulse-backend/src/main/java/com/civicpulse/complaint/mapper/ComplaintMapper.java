package com.civicpulse.complaint.mapper;

import com.civicpulse.complaint.dto.AttachmentResponse;
import com.civicpulse.complaint.dto.ComplaintResponse;
import com.civicpulse.complaint.dto.ComplaintSummaryResponse;
import com.civicpulse.complaint.dto.DepartmentRef;
import com.civicpulse.complaint.dto.StatusHistoryResponse;
import com.civicpulse.complaint.dto.UserRef;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintAttachment;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.department.entity.Department;
import com.civicpulse.user.entity.User;
import java.util.List;

/** Entity -> DTO mapping. Call inside a transaction (touches lazy associations). */
public final class ComplaintMapper {

    private ComplaintMapper() {
    }

    public static DepartmentRef department(Department d) {
        return d == null ? null : new DepartmentRef(d.getId(), d.getName(), d.getCode());
    }

    public static UserRef user(User u) {
        return u == null ? null : new UserRef(u.getId(), u.getFullName());
    }

    public static ComplaintSummaryResponse toSummary(Complaint c) {
        return new ComplaintSummaryResponse(c.getId(), c.getComplaintNumber(), c.getTitle(), c.getCategory(),
                c.getPriority(), c.getStatus(), c.getLatitude(), c.getLongitude(),
                department(c.getCurrentDepartment()), user(c.getCurrentOfficer()), c.getCreatedAt());
    }

    public static ComplaintResponse toResponse(Complaint c, List<AttachmentResponse> attachments) {
        return new ComplaintResponse(c.getId(), c.getComplaintNumber(), c.getTitle(), c.getDescription(),
                c.getCategory(), c.getPriority(), c.getStatus(), c.getLatitude(), c.getLongitude(),
                c.getAddressText(), user(c.getCitizen()), department(c.getCurrentDepartment()),
                user(c.getCurrentOfficer()), c.getDuplicateOf() == null ? null : c.getDuplicateOf().getId(),
                c.getReopenCount(), c.getResolvedAt(), c.getClosedAt(), c.getCreatedAt(), c.getUpdatedAt(),
                attachments);
    }

    public static AttachmentResponse toAttachment(Long complaintId, ComplaintAttachment a) {
        return new AttachmentResponse(a.getId(), a.getOriginalName(), a.getContentType(), a.getSizeBytes(),
                "/api/v1/complaints/" + complaintId + "/attachments/" + a.getId() + "/file", a.getCreatedAt());
    }

    public static StatusHistoryResponse toHistory(ComplaintStatusHistory h) {
        return new StatusHistoryResponse(h.getId(), h.getPreviousStatus(), h.getNewStatus(), user(h.getChangedBy()),
                h.getChangedAt(), h.getRemarks());
    }
}
