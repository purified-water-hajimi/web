package com.example.adplatform.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.entity.Ad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AdRepository extends JpaRepository<Ad, Long> {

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
            set ad.status = APPROVED
            where ad.id = :adId
             and ad.status = PENDING
            """)
    int approvePendingAd(@Param("adId") long adId);

    @Modifying
    @Transactional
    @Query("""
            update Ad ad
            set ad.status = REJECTED, ad.rejectionReason = :reason
            where ad.id = :adId
             and ad.status = PENDING
            """)
    int rejectPendingAd(@Param("adId") long adId, @Param("reason") String reason);

    @Modifying
    @Transactional
    @Query("""
            update Ad ad
            set ad.imgUrl = :imgUrl, ad.budget = :budget,
                ad.status = PENDING, ad.rejectionReason = null
            where ad.id = :adId
              and ad.merchantId = :merchantId
              and ad.status = REJECTED
            """)
    int resubmitRejectedAd(@Param("adId") long adId,
                           @Param("merchantId") long merchantId,
                           @Param("imgUrl") String imgUrl,
                           @Param("budget") BigDecimal budget);
}
