package com.example.adplatform.service;

import com.example.adplatform.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService implements UserDetailsService {

    private final UserRepository userRepo;

    public AccountService(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginUser loadUserByUsername(String username) {
        var user = userRepo.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("账号不存在"));
        var member = user.getMember();
        String role = user.getRole().getCode();
        boolean validMember = member == null
                ? "ADMIN".equals(role)
                : member.isEnabled() && role.equals(member.getType());
        return new LoginUser(user, user.isEnabled() && validMember);
    }
}
