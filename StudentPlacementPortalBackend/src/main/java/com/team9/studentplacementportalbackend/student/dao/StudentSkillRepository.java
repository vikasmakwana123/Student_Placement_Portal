package com.team9.studentplacementportalbackend.student.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findAllByStudentIdOrderBySkillNameAsc(Long studentId);

    Optional<StudentSkill> findByStudentIdAndSkillNameIgnoreCase(Long studentId, String skillName);

    Optional<StudentSkill> findBySkillIdAndStudentId(Long skillId, Long studentId);
}
