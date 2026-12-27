package com.team9.studentplacementportalbackend.student.dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "student_skills")
public class StudentSkill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "skill_id")
    private Long skillId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "skill_name", nullable = false, length = 100)
    private String skillName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "proficiency_level", nullable = false, columnDefinition = "skill_level")
    private SkillLevel proficiencyLevel = SkillLevel.Basic;

    protected StudentSkill() {
    }

    public StudentSkill(Long studentId, String skillName, SkillLevel proficiencyLevel) {
        this.studentId = studentId;
        this.skillName = skillName;
        this.proficiencyLevel = proficiencyLevel;
    }

    public Long getSkillId() {
        return skillId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getSkillName() {
        return skillName;
    }

    public SkillLevel getProficiencyLevel() {
        return proficiencyLevel;
    }

    public void setProficiencyLevel(SkillLevel proficiencyLevel) {
        this.proficiencyLevel = proficiencyLevel;
    }
}
