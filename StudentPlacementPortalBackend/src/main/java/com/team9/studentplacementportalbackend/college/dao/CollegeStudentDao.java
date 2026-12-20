package com.team9.studentplacementportalbackend.college.dao;

import com.team9.studentplacementportalbackend.college.dto.CollegeStudentResponse;
import com.team9.studentplacementportalbackend.student.dao.PlacementStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CollegeStudentDao {
    private final EntityManager entityManager;

    public CollegeStudentDao(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public List<CollegeStudentResponse> findStudents(
            Long collegeId, Long departmentId, PlacementStatus placementStatus) {
        StringBuilder jpql = new StringBuilder("""
                select new com.team9.studentplacementportalbackend.college.dto.CollegeStudentResponse(
                    s.studentId, u.email, s.studentName, s.phoneNo, d.departmentName,
                    s.graduationYear, s.cgpa, s.placementStatus, s.approvalStatus)
                from StudentProfile s, UserAccount u, Department d
                where s.userId = u.userId
                  and s.departmentId = d.deptId
                  and s.collegeId = :collegeId
                """);
        if (departmentId != null) {
            jpql.append(" and s.departmentId = :departmentId");
        }
        if (placementStatus != null) {
            jpql.append(" and s.placementStatus = :placementStatus");
        }
        jpql.append(" order by s.studentName asc");

        TypedQuery<CollegeStudentResponse> query =
                entityManager.createQuery(jpql.toString(), CollegeStudentResponse.class)
                        .setParameter("collegeId", collegeId);
        if (departmentId != null) {
            query.setParameter("departmentId", departmentId);
        }
        if (placementStatus != null) {
            query.setParameter("placementStatus", placementStatus);
        }
        return query.getResultList();
    }
}
