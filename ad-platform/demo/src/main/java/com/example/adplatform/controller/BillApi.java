package com.example.adplatform.controller;

import java.util.Map;

import com.example.adplatform.service.BillService;
import com.example.adplatform.service.LoginUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class BillApi {
    private final BillService bills;

    public BillApi(BillService bills) {
        this.bills = bills;
    }

    @PostMapping("/api/publisher/slots/events")
    Map<String, String> report(@AuthenticationPrincipal LoginUser user, @RequestBody BillService.Event event) {
        String result = bills.report(user.getMemberId(), event);
        return switch (result) {
            case "forbidden" -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权结算此投放");
            case "unseen" -> throw new ResponseStatusException(HttpStatus.CONFLICT, "尚未记录曝光");
            case "exhausted" -> throw new ResponseStatusException(HttpStatus.CONFLICT, "广告余额不足");
            default -> Map.of("result", result);
        };
    }
}
