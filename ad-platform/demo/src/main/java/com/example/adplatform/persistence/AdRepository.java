package com.example.adplatform.persistence;

import java.util.List;

import com.example.adplatform.domain.AdStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AdRepository extends JpaRepository<Ad, Long> {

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
}
