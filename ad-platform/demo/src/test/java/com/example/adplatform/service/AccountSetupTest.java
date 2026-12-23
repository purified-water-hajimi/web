package com.example.adplatform.service;

import java.util.UUID;

import com.example.adplatform.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AccountSetupTest {

    @Autowired
    private AccountSetup setup;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder encoder;

    private final String admin = UUID.randomUUID().toString();
    private final String first = UUID.randomUUID().toString();
    private final String second = UUID.randomUUID().toString();

    @Test
    void createsUsersOnce() {
        setup.init(admin, first, second);
        setup.init(second, admin, first);

        var owner = users.findByUsername("admin").orElseThrow();
        var shop = users.findByUsername("merchant").orElseThrow();
        var other = users.findByUsername("merchant-b").orElseThrow();
        assertEquals("ADMIN", owner.getRole().getCode());
        assertEquals(1L, shop.getMember().getId());
        assertEquals(2L, other.getMember().getId());
        assertTrue(encoder.matches(admin, owner.getPasswordHash()));
        assertTrue(encoder.matches(first, shop.getPasswordHash()));
        assertTrue(encoder.matches(second, other.getPasswordHash()));
    }

    @Test
    void rejectsBlankPwd() {
        assertThrows(IllegalArgumentException.class, () -> setup.init(admin, first, " "));
        assertTrue(users.findByUsername("admin").isEmpty());
    }

    @Test
    void checksPwdSize() {
        assertThrows(IllegalArgumentException.class, () -> setup.init("界".repeat(25), first, second));
        assertEquals(0, users.count());
    }
}
