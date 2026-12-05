package com.example.adplatform.persistence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdRepository extends JpaRepository<Ad, Long> {

    List<Ad> findAllByMerchantIdOrderByIdAsc(long merchantId);

    List<Ad> findAllByMerchantIdAndStatusOrderByIdAsc(
            long merchantId, String status);
}