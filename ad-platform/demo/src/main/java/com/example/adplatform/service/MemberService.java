package com.example.adplatform.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.NoSuchElementException;

import com.example.adplatform.dto.MemberRow;
import com.example.adplatform.entity.PlatformMember;
import com.example.adplatform.repository.MemberRepo;
import com.example.adplatform.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    public enum Result { CHANGED, UNCHANGED, MISSING }

    private final MemberRepo members;

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public MemberService(MemberRepo members, UserRepository users, PasswordEncoder encoder) {
        this.members = members;
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional
    public MemberRow create(String name, String type, String login, String pwd) {
        if (!"ADVERTISER".equals(type) && !"PUBLISHER".equals(type)) {
            throw new IllegalArgumentException("请选择电商或媒体");
        }
        if (name == null || name.isBlank() || name.strip().length() > 120) {
            throw new IllegalArgumentException("会员名称需填写 1 至 120 个字符");
        }
        var member = members.save(new PlatformMember(name.strip(), type));
        assign(member, login, pwd);
        return new MemberRow(member.getId(), member.getName(), type, member.isEnabled());
    }

    @Transactional
    public void addStaff(long id, String login, String pwd) {
        var member = members.findById(id).orElseThrow(NoSuchElementException::new);
        if (!member.isEnabled()) throw new IllegalArgumentException("请先启用会员");
        assign(member, login, pwd);
    }

    private void assign(PlatformMember member, String login, String pwd) {
        if (login == null || !login.matches("[a-zA-Z0-9._-]{3,64}")) {
            throw new IllegalArgumentException("账号需 3 至 64 位，仅限字母、数字、点、下划线和短横线");
        }
        if (pwd == null || pwd.isBlank() || pwd.codePointCount(0, pwd.length()) < 8
                || pwd.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("密码至少 8 个字符，UTF-8 编码后最多 72 字节");
        }
        users.addStaff(login, encoder.encode(pwd), member.getType(), member.getId());
    }

    @Transactional(readOnly = true)
    public List<MemberRow> list(String type) {
        var rows = type.isEmpty() ? members.findAllByOrderByIdAsc() : members.findByTypeOrderByIdAsc(type);
        return rows.stream()
                .map(m -> new MemberRow(m.getId(), m.getName(), m.getType(), m.isEnabled()))
                .toList();
    }

    @Transactional
    public Result setEnabled(long id, boolean enabled) {
        if (members.setEnabled(id, enabled) == 1) {
            return Result.CHANGED;
        }
        return members.existsById(id) ? Result.UNCHANGED : Result.MISSING;
    }
}
