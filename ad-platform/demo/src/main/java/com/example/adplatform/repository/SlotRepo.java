package com.example.adplatform.repository;

import java.util.List;

import com.example.adplatform.entity.Slot;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

public interface SlotRepo extends Repository<Slot, Long> {
    List<Slot> findByMemberIdOrderByIdDesc(long memberId);

    @Query(value = "SELECT id FROM slots WHERE member_id=?1 AND code=?2 AND enabled=1 FOR SHARE", nativeQuery = true)
    Long active(long owner, String code);

    @Modifying
    @Query(value = "INSERT INTO deliveries(id,slot_id,ad_id,visitor) VALUES (?1,?2,?3,?4)", nativeQuery = true)
    void recordDelivery(String id, long slot, long ad, String visitor);

    @Transactional
    Slot save(Slot slot);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update Slot s set s.enabled = ?3 where s.memberId = ?1 and s.code = ?2")
    int toggle(long owner, String code, boolean enabled);
}
