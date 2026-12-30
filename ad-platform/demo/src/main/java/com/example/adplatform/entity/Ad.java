package com.example.adplatform.entity;

import java.math.BigDecimal;

import com.example.adplatform.domain.AdStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ads")
public class Ad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "review_version", nullable = false)
    private long version;

    public long getVersion() {
        return version;
    }

    @Column(name = "merchant_id", nullable = false)
    private Long merchantId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 40)
    private String category;

    public String getCategory() {
        return category;
    }

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private AdStatus status;

    @Column(name = "rejection_reason", length = 255)
    private String rejectionReason;

    @Column(name = "creative_url", length = 500)
    private String imgUrl;

    @Column(name = "budget_amount", precision = 12, scale = 2)
    private BigDecimal budget;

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

    public String getImgUrl() {
        return imgUrl;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public AdStatus getStatus() {
        return status;
    }

    public Ad(long merchantId, String name, String imgUrl, BigDecimal budget, String category) {
        this.category = category;
        this.merchantId = merchantId;
        this.name = name;
        this.imgUrl = imgUrl;
        this.budget = budget;
        this.status = AdStatus.PENDING;
    }
}
