package com.example.shop;

import java.security.Principal;
import java.util.NoSuchElementException;
import java.util.Map;
import org.springframework.http.ResponseEntity;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdApi {
    private final AdService ads;

    public AdApi(AdService ads) {
        this.ads = ads;
    }

    @GetMapping("/seller/products/{id}/ads")
    PlatformClient.Review[] reviews(Principal user, @PathVariable long id) {
        return ads.reviews(user.getName(), id);
    }

    @PostMapping("/seller/products/{id}/ads")
    @ResponseStatus(HttpStatus.CREATED)
    PlatformClient.Receipt submit(Principal user, @PathVariable long id, @RequestBody AdService.Form form) {
        return ads.submit(user.getName(), id, form);
    }

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<Map<String, String>> missing() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "商品不存在"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> failed(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("message", ex.getMessage()));
    }
}
