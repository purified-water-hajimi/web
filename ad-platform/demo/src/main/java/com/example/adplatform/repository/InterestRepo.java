package com.example.adplatform.repository;

import java.util.Optional;

import com.example.adplatform.entity.Interest;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface InterestRepo extends Repository<Interest, String> {

    Optional<Interest> findById(String visitor);

    @Query(value = "SELECT tag FROM interest_tags WHERE visitor=:visitor", nativeQuery = true)
    String tag(String visitor);

    @Modifying
    @Query(value = "DELETE FROM interest_tags WHERE visitor=:visitor", nativeQuery = true)
    void clearTag(String visitor);

    @Modifying
    @Query(value = """
            INSERT INTO interest_tags(visitor,tag) VALUES (:visitor,:tag)
            ON DUPLICATE KEY UPDATE tag=:tag
            """, nativeQuery = true)
    void setTag(String visitor, String tag);

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO view_events (member_id,event_id,visitor,product_id,category,viewed_at)
            VALUES (:member,:event,:visitor,:product,:category,:time)
            """, nativeQuery = true)
    int recordView(long member, String event, String visitor, long product, String category, long time);

    @Modifying
    @Query(value = """
            INSERT INTO interest_clock (visitor,latest) VALUES (:visitor,0)
            ON DUPLICATE KEY UPDATE latest=interest_clock.latest
            """, nativeQuery = true)
    void initClock(String visitor);

    @Modifying
    @Query(value = "UPDATE interest_clock SET latest=:time WHERE visitor=:visitor AND latest < :time", nativeQuery = true)
    int advance(String visitor, long time);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            INSERT INTO interests (visitor, category) VALUES (:visitor, :category)
            ON DUPLICATE KEY UPDATE category = :category
            """, nativeQuery = true)
    void put(@Param("visitor") String visitor, @Param("category") String category);
}
