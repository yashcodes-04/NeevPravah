package com.neevpravah.credit.model;

import com.neevpravah.auth.model.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "bank_histories")
public class BankHistoryRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "bank_name", nullable = false, length = 128)
    private String bankName;

    @Column(name = "account_number", nullable = false, length = 64)
    private String accountNumber;

    @Column(name = "avg_monthly_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal avgMonthlyBalance = BigDecimal.ZERO;

    @Column(name = "monthly_inflow", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyInflow = BigDecimal.ZERO;

    @Column(name = "monthly_outflow", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyOutflow = BigDecimal.ZERO;

    @Column(name = "bounces_last_6m", nullable = false)
    private int bouncesLast6m = 0;

    @Column(name = "has_salary_credits", nullable = false)
    private boolean salaryCredits = false;

    @Column(name = "months_analyzed", nullable = false)
    private int monthsAnalyzed = 6;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getAvgMonthlyBalance() { return avgMonthlyBalance; }
    public void setAvgMonthlyBalance(BigDecimal avgMonthlyBalance) { this.avgMonthlyBalance = avgMonthlyBalance; }

    public BigDecimal getMonthlyInflow() { return monthlyInflow; }
    public void setMonthlyInflow(BigDecimal monthlyInflow) { this.monthlyInflow = monthlyInflow; }

    public BigDecimal getMonthlyOutflow() { return monthlyOutflow; }
    public void setMonthlyOutflow(BigDecimal monthlyOutflow) { this.monthlyOutflow = monthlyOutflow; }

    public int getBouncesLast6m() { return bouncesLast6m; }
    public void setBouncesLast6m(int bouncesLast6m) { this.bouncesLast6m = bouncesLast6m; }

    public boolean isSalaryCredits() { return salaryCredits; }
    public void setSalaryCredits(boolean salaryCredits) { this.salaryCredits = salaryCredits; }

    public int getMonthsAnalyzed() { return monthsAnalyzed; }
    public void setMonthsAnalyzed(int monthsAnalyzed) { this.monthsAnalyzed = monthsAnalyzed; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
