package com.team9.studentplacementportalbackend.auth.dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dept_id")
    private Long deptId;

    @Column(name = "college_id", nullable = false)
    private Long collegeId;

    @Column(name = "department_name", nullable = false, length = 150)
    private String departmentName;

    protected Department() {
    }

    public Department(Long collegeId, String departmentName) {
        this.collegeId = collegeId;
        this.departmentName = departmentName;
    }

    public Long getDeptId() {
        return deptId;
    }

    public Long getCollegeId() {
        return collegeId;
    }

    public String getDepartmentName() {
        return departmentName;
    }
}
