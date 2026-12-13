package com.team9.studentplacementportalbackend.auth.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    boolean existsByDeptIdAndCollegeId(Long deptId, Long collegeId);
    boolean existsByCollegeIdAndDepartmentNameIgnoreCase(Long collegeId, String departmentName);
    List<Department> findAllByCollegeIdOrderByDepartmentNameAsc(Long collegeId);
}
