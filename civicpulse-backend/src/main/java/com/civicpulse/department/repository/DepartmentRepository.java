package com.civicpulse.department.repository;

import com.civicpulse.department.entity.Department;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByCodeIgnoreCase(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    List<Department> findAllByOrderByNameAsc();

    List<Department> findAllByActiveTrueOrderByNameAsc();
}
