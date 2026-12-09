package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;

/** Admin override of category and/or priority. At least one field must be provided. */
public record ClassificationUpdateRequest(Category category, Priority priority) {
}
