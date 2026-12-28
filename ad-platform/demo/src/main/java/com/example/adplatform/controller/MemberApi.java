package com.example.adplatform.controller;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import com.example.adplatform.dto.MemberRow;
import com.example.adplatform.service.MemberService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/members")
public class MemberApi {

    private final MemberService members;

    public MemberApi(MemberService members) {
        this.members = members;
    }

    record Change(long id, boolean enabled, boolean changed) {}
    record Form(String name, String type, String login, String password) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    MemberRow create(@RequestBody Form form) {
        return members.create(form.name(), form.type(), form.login(), form.password());
    }

    @PostMapping("/{id}/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Long> addStaff(@PathVariable long id, @RequestBody Form form) {
        members.addStaff(id, form.login(), form.password());
        return Map.of("memberId", id);
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String, String> missing() {
        return Map.of("message", "会员不存在");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    Map<String, String> conflict() {
        return Map.of("message", "账号已存在，请换一个登录账号");
    }

    @GetMapping
    List<MemberRow> list(@RequestParam(defaultValue = "") String type) {
        checkType(type);
        return members.list(type);
    }

    @PostMapping("/{id}/{action:enable|disable}")
    Change update(@PathVariable long id, @PathVariable String action,
                  @RequestParam(defaultValue = "") String type) {
        checkType(type);
        boolean enabled = action.equals("enable");
        return switch (members.setEnabled(id, enabled)) {
            case CHANGED -> new Change(id, enabled, true);
            case UNCHANGED -> new Change(id, enabled, false);
            case MISSING -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "会员不存在");
        };
    }

    private static void checkType(String type) {
        if (!type.isEmpty() && !type.equals("ADVERTISER") && !type.equals("PUBLISHER")) {
            throw new IllegalArgumentException("会员类型无效");
        }
    }
}
