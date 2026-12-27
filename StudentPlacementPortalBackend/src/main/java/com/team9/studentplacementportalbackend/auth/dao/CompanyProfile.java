package com.team9.studentplacementportalbackend.auth.dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "companies")
public class CompanyProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "company_id")
    private Long companyId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "company_name", nullable = false, length = 255)
    private String companyName;

    @Column(columnDefinition = "text")
    private String website;

    @Column(name = "contact_person", length = 150)
    private String contactPerson;

    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    @Column(name = "company_description", columnDefinition = "text")
    private String companyDescription;

    @Column(name = "created_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    private Instant createdAt = Instant.now();

    protected CompanyProfile() {
    }

    public CompanyProfile(Long userId, String companyName, String website, String contactPerson,
                          String contactPhone, String companyDescription) {
        this.userId = userId;
        this.companyName = companyName;
        this.website = website;
        this.contactPerson = contactPerson;
        this.contactPhone = contactPhone;
        this.companyDescription = companyDescription;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getWebsite() {
        return website;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public String getCompanyDescription() {
        return companyDescription;
    }

    public void updateProfile(
            String companyName,
            String website,
            String contactPerson,
            String contactPhone,
            String companyDescription) {
        this.companyName = companyName;
        this.website = website;
        this.contactPerson = contactPerson;
        this.contactPhone = contactPhone;
        this.companyDescription = companyDescription;
    }
}
