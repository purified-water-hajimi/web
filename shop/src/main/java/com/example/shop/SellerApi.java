package com.example.shop;

import java.security.Principal;
import java.util.NoSuchElementException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/seller")
public class SellerApi {
    private final SellerService service;

    public SellerApi(SellerService service) {
        this.service = service;
    }

    record Session(String login, String header, String token) {}

    @GetMapping(produces = "text/html")
    ClassPathResource page() {
        return new ClassPathResource("static/index.html");
    }

    @GetMapping("/session")
    Session session(Principal user, CsrfToken csrf) {
        return new Session(user == null ? null : user.getName(), csrf.getHeaderName(), csrf.getToken());
    }

    @GetMapping("/products")
    SellerService.Catalog list(Principal user) {
        return service.list(user.getName());
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    void add(Principal user, @RequestBody Item item) {
        service.save(user.getName(), null, item);
    }

    @PostMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void edit(Principal user, @PathVariable long id, @RequestBody Item item) {
        service.save(user.getName(), id, item);
    }

    @PostMapping("/products/{id}/{action:show|hide}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void toggle(Principal user, @PathVariable long id, @PathVariable String action) {
        service.toggle(user.getName(), id, action.equals("show"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void invalid() {}

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void missing() {}
}
