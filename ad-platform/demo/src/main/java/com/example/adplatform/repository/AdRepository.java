package com.example.adplatform.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.entity.Ad;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AdRepository extends JpaRepository<Ad, Long> {

    interface Result {
        Long getId();
        String getName();
        String getStatus();
        String getReason();
        String getImgUrl();
        BigDecimal getBudget();
    }

    @Query(value = """
            SELECT a.id, a.name, a.status, a.rejection_reason AS reason, a.budget_amount AS budget,
                   a.creative_url AS imgUrl
            FROM ad_sources s
            JOIN ads a ON a.id=s.ad_id AND a.merchant_id=s.merchant_id
            WHERE s.merchant_id=?1 AND s.product_id=?2
            ORDER BY a.id DESC
            """, nativeQuery = true)
    List<Result> byProduct(long owner, long productId);

    @Query(value = """
            SELECT a.* FROM ads a
            JOIN platform_members m ON m.id=a.merchant_id AND m.enabled=1 AND m.member_type='ADVERTISER'
            LEFT JOIN ad_spend s ON s.ad_id=a.id
            WHERE a.status='APPROVED' AND a.category IN (?1, ?2)
              AND a.budget_amount - COALESCE(s.spent, 0) >= 0.01
              AND (a.creative_url LIKE 'https://_%' OR a.creative_url LIKE 'http://_%')
            ORDER BY (a.category = ?1) DESC, RAND()
            """, nativeQuery = true)
    List<Ad> candidates(String category, String general, Pageable page);

    boolean existsByIdAndMerchantId(long id, long merchantId);

    Optional<Ad> findByIdAndMerchantIdAndStatus(long id, long merchantId, AdStatus status);

    List<Ad> findAllByMerchantIdOrderByIdAsc(long merchantId);

    List<Ad> findAllByStatusOrderByIdAsc(AdStatus status);

    List<Ad> findAllByMerchantIdAndStatusOrderByIdAsc(
            long merchantId, AdStatus status);

    @Modifying
    @Transactional
    @Query("""
            update Ad ad
            set ad.status = APPROVED, ad.version = ad.version + 1
            where ad.id = :adId
             and ad.status = PENDING
             and ad.version = :version
            """)
    int approvePendingAd(@Param("adId") long adId, @Param("version") long version);

    @Modifying
    @Transactional
    @Query("""
            update Ad ad
            set ad.status = REJECTED, ad.rejectionReason = :reason, ad.version = ad.version + 1
            where ad.id = :adId
             and ad.status = PENDING
             and ad.version = :version
            """)
    int rejectPendingAd(@Param("adId") long adId, @Param("version") long version, @Param("reason") String reason);

    @Modifying
    @Transactional
    @Query("""
            update Ad ad
            set ad.imgUrl = :imgUrl, ad.budget = :budget,
                ad.status = PENDING, ad.rejectionReason = null, ad.version = ad.version + 1
            where ad.id = :adId
              and ad.merchantId = :merchantId
              and ad.status = REJECTED
            """)
    int resubmitRejectedAd(@Param("adId") long adId,
                           @Param("merchantId") long merchantId,
                           @Param("imgUrl") String imgUrl,
                           @Param("budget") BigDecimal budget);
}
