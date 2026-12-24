package com.example.adplatform.controller;

import java.util.List;
import java.util.Map;

import com.example.adplatform.service.LoginUser;
import com.example.adplatform.service.SlotService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/publisher/slots")
public class SlotApi {
    private final SlotService slots;

    public SlotApi(SlotService slots) {
        this.slots = slots;
    }

    record Draft(String code, String name) {}

    @GetMapping
    List<SlotService.Row> list(@AuthenticationPrincipal LoginUser user) {
        return slots.list(user.getMemberId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, String> create(@AuthenticationPrincipal LoginUser user, @RequestBody Draft draft) {
        try {
            slots.create(user.getMemberId(), draft.code(), draft.name());
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该广告位编号已存在", ex);
        }
        return Map.of("message", "广告位已创建");
    }

    @PostMapping("/{code}/{action:enable|disable}")
    Map<String, String> toggle(@AuthenticationPrincipal LoginUser user, @PathVariable String code,
                               @PathVariable String action) {
        boolean enabled = action.equals("enable");
        if (!slots.toggle(user.getMemberId(), code, enabled)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "未找到广告位");
        }
        return Map.of("message", enabled ? "广告位已启用" : "广告位已停用");
    }
}
