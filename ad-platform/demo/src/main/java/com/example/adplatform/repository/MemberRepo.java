package com.example.adplatform.repository;

import java.util.List;
import java.util.Optional;

import com.example.adplatform.entity.PlatformMember;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MemberRepo extends Repository<PlatformMember, Long> {

    PlatformMember save(PlatformMember member);

    Optional<PlatformMember> findById(Long id);

    List<PlatformMember> findAllByOrderByIdAsc();

    List<PlatformMember> findByTypeOrderByIdAsc(String type);

    boolean existsById(Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update PlatformMember m set m.enabled = :enabled
            where m.id = :id and m.enabled <> :enabled
            """)
    int setEnabled(@Param("id") long id, @Param("enabled") boolean enabled);
}
