package com.example.shop;

import java.security.Principal;
import java.util.NoSuchElementException;
import java.util.Map;
import org.springframework.http.ResponseEntity;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AdApi {
    private final AdService ads;

    public AdApi(AdService ads) {
        this.ads = ads;
    }

    @PostMapping("/seller/products/{id}/ads")
    @ResponseStatus(HttpStatus.CREATED)
    PlatformClient.Receipt submit(Principal user, @PathVariable long id, @RequestBody AdService.Form form) {
        try {
            return ads.submit(user.getName(), id, form);
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在");
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, ex.getMessage());
        }
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason()));
    }
}
