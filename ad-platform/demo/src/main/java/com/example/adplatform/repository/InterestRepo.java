package com.example.adplatform.repository;

import java.util.Optional;

import com.example.adplatform.entity.Interest;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface InterestRepo extends Repository<Interest, String> {

    Optional<Interest> findById(String visitor);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO interests (visitor, category) VALUES (:visitor, :category)
            ON DUPLICATE KEY UPDATE category = :category
            """, nativeQuery = true)
    void put(@Param("visitor") String visitor, @Param("category") String category);
}
