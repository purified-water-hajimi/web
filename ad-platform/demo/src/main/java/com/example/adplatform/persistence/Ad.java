package com.example.adplatform.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "ads")
public class Ad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_id", nullable = false)
    private Long merchantId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "rejection_reason", length = 255)
    private String rejectionReason;

    @Column(name = "creative_url", length = 500)
    private String creativeUrl;

    @Column(name = "budget_amount", precision = 12, scale = 2)
    private BigDecimal budgetAmount;

    protected Ad() {
    }

    public Long getId() {
        return id;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public Ad(long merchantId, String name, String creativeUrl, BigDecimal budgetAmount) {
        this.merchantId = merchantId;
        this.name = name;
        this.creativeUrl = creativeUrl;
        this.budgetAmount = budgetAmount;
        this.status = "PENDING";
    }
}
