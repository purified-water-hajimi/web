package com.example.adplatform.repository;

import java.util.Optional;

import com.example.adplatform.entity.PlatformUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends Repository<PlatformUser, Long> {

    @EntityGraph(attributePaths = {"role", "member"})
    Optional<PlatformUser> findByUsername(String username);

    long count();

    @Modifying
    @Query(value = """
            INSERT INTO platform_users(username, password_hash, role_code, member_id)
            VALUES (?1, ?2, ?3, ?4)
            """, nativeQuery = true)
    void addStaff(String login, String hash, String role, long memberId);

    @Modifying
    @Query(value = "INSERT INTO platform_members(name, member_type) VALUES (?1, 'PUBLISHER')", nativeQuery = true)
    void addMedia(String name);

    @Modifying
    @Query(value = """
            INSERT INTO platform_users(username, password_hash, role_code, member_id)
            VALUES (?1, ?2, 'PUBLISHER', LAST_INSERT_ID())
            """, nativeQuery = true)
    void addLogin(String login, String hash);

    @Modifying
    @Query(value = """
            INSERT INTO platform_users (username, password_hash, role_code, member_id)
            VALUES ('admin', :admin, 'ADMIN', NULL),
                   ('merchant', :first, 'ADVERTISER', 1),
                   ('merchant-b', :second, 'ADVERTISER', 2)
            """, nativeQuery = true)
    void seedUsers(@Param("admin") String adminHash, @Param("first") String firstHash,
                            @Param("second") String secondHash);
}
