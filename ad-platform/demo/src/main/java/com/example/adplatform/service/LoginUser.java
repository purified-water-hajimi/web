package com.example.adplatform.service;

import com.example.adplatform.entity.PlatformUser;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public final class LoginUser extends User {

    private final Long memberId;

    LoginUser(PlatformUser user, boolean enabled) {
        super(user.getUsername(), user.getPasswordHash(), enabled, true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().getCode()));
        memberId = user.getMember() == null ? null : user.getMember().getId();
    }

    public Long getMemberId() {
        return memberId;
    }
}
