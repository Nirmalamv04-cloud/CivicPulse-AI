package com.civicpulse.user.service;

/**
 * Port owned by the user module and implemented by the department module, so that user management can
 * validate department ids without depending on the department package (avoids a module cycle).
 */
public interface DepartmentDirectory {

    boolean isActiveDepartment(Long departmentId);
}
