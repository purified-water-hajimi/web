package com.example.shop;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/products")
public class ProductApi {

    private final ProductService products;

    public ProductApi(ProductService products) {
        this.products = products;
    }

    record Visit(String visitor) {}

    @GetMapping
    List<Product> list() {
        return products.list();
    }

    @PostMapping("/{id}/views")
    ProductService.Detail open(@PathVariable long id, @RequestBody Visit visit) {
        return products.open(id, visit.visitor());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void invalid() {}

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void missing() {}
}
