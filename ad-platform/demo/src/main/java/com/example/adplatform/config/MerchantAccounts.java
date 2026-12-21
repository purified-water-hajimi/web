package com.example.adplatform.config;

import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.stereotype.Component;

@Component
public class MerchantAccounts {

    private final Map<String, Long> ids = new HashMap<>();

    public MerchantAccounts(InMemoryUserDetailsManager users,
            @Value("${ad.merchant.password:}") String firstPwd,
            @Value("${ad.second.password:}") String secondPwd) {
        register(users, "merchant", 1L, firstPwd);
        register(users, "merchant-b", 2L, secondPwd);
    }

    private void register(InMemoryUserDetailsManager users, String name, long id, String pwd) {
        if (pwd.isBlank()) {
            return;
        }
        var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        users.createUser(User.withUsername(name)
                .password(encoder.encode(pwd))
                .roles("ADVERTISER")
                .build());
        ids.put(name, id);
    }

    public boolean enabled() {
        return !ids.isEmpty();
    }

    public long idOf(Principal user) {
        if (!enabled()) {
            return 1L;
        }
        Long id = user == null ? null : ids.get(user.getName());
        if (id == null) {
            throw new AccessDeniedException("未绑定商家账号");
        }
        return id;
    }
}
