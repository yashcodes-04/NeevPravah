package com.neevpravah.credit.model;

import com.neevpravah.auth.model.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "credit_assessments")
public class CreditAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "trust_score", nullable = false)
    private int trustScore; // 300 to 900 (INTERNAL / BANK ONLY)

    @Column(name = "fd_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal fdScore;

    @Column(name = "bank_discipline_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal bankDisciplineScore;

    @Column(name = "nominee_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal nomineeScore;

    @Column(name = "qualitative_band", nullable = false, length = 32)
    private String qualitativeBand; // 'EXCELLENT', 'STRONG', 'GOOD', 'NEEDS_IMPROVEMENT'

    @Column(name = "eligible_loan_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal eligibleLoanAmount;

    @Column(name = "collateral_fd_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal collateralFdLimit;

    @Column(name = "unsecured_cashflow_limit", nullable = false, precision = 15, scale = 2)
    private BigDecimal unsecuredCashflowLimit;

    @Column(name = "risk_tier", nullable = false, length = 32)
    private String riskTier; // 'LOW', 'MODERATE', 'HIGH'

    @Column(name = "assessment_notes", columnDefinition = "TEXT")
    private String assessmentNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public int getTrustScore() { return trustScore; }
    public void setTrustScore(int trustScore) { this.trustScore = trustScore; }

    public BigDecimal getFdScore() { return fdScore; }
    public void setFdScore(BigDecimal fdScore) { this.fdScore = fdScore; }

    public BigDecimal getBankDisciplineScore() { return bankDisciplineScore; }
    public void setBankDisciplineScore(BigDecimal bankDisciplineScore) { this.bankDisciplineScore = bankDisciplineScore; }

    public BigDecimal getNomineeScore() { return nomineeScore; }
    public void setNomineeScore(BigDecimal nomineeScore) { this.nomineeScore = nomineeScore; }

    public String getQualitativeBand() { return qualitativeBand; }
    public void setQualitativeBand(String qualitativeBand) { this.qualitativeBand = qualitativeBand; }

    public BigDecimal getEligibleLoanAmount() { return eligibleLoanAmount; }
    public void setEligibleLoanAmount(BigDecimal eligibleLoanAmount) { this.eligibleLoanAmount = eligibleLoanAmount; }

    public BigDecimal getCollateralFdLimit() { return collateralFdLimit; }
    public void setCollateralFdLimit(BigDecimal collateralFdLimit) { this.collateralFdLimit = collateralFdLimit; }

    public BigDecimal getUnsecuredCashflowLimit() { return unsecuredCashflowLimit; }
    public void setUnsecuredCashflowLimit(BigDecimal unsecuredCashflowLimit) { this.unsecuredCashflowLimit = unsecuredCashflowLimit; }

    public String getRiskTier() { return riskTier; }
    public void setRiskTier(String riskTier) { this.riskTier = riskTier; }

    public String getAssessmentNotes() { return assessmentNotes; }
    public void setAssessmentNotes(String assessmentNotes) { this.assessmentNotes = assessmentNotes; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
}
