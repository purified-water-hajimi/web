package com.example.adplatform.controller;

import com.example.adplatform.service.DeliveryService;
import com.example.adplatform.service.LoginUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class DeliveryApi {
    private final DeliveryService service;

    public DeliveryApi(DeliveryService service) {
        this.service = service;
    }

    record Request(String visitor) {}

    @PostMapping("/api/publisher/slots/{code}/deliver")
    DeliveryService.Result deliver(@AuthenticationPrincipal LoginUser user, @PathVariable String code,
                                   @RequestBody Request req) {
        var result = service.deliver(user.getMemberId(), code, req.visitor());
        if (result == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "广告位不存在或已停用");
        }
        return result;
    }
}
