package com.example.adplatform.repository;

import java.util.Optional;

import com.example.adplatform.entity.PlatformUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface UserRepository extends Repository<PlatformUser, Long> {

    @EntityGraph(attributePaths = {"role", "member"})
    Optional<PlatformUser> findByUsername(String username);
}
