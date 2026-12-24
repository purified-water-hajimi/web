package com.example.adplatform.service;

import java.nio.charset.StandardCharsets;

import com.example.adplatform.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountSetup {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AccountSetup(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public void init(String admin, String first, String second) {
        if (users.count() != 0) {
            return;
        }
        users.seedUsers(hash(admin), hash(first), hash(second));
    }

    @Transactional
    public void media(String login, String name, String pwd) {
        if (pwd == null || users.findByUsername(login).isPresent()) return;
        users.addMedia(name);
        users.addLogin(login, hash(pwd));
    }

    private String hash(String pwd) {
        if (pwd == null || pwd.isBlank() || pwd.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("初始化密码不能为空，UTF-8 编码后最多 72 字节");
        }
        return encoder.encode(pwd);
    }
}
