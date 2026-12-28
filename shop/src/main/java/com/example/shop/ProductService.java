package com.example.shop;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

@Service
public class ProductService {

    private final ProductMapper products;
    private final PlatformClient client;

    public ProductService(ProductMapper products, PlatformClient client) {
        this.products = products;
        this.client = client;
    }

    public List<Product> list() {
        return products.list();
    }

    public record Detail(Product product, boolean reported) {}

    public Detail open(long id, String visitor) {
        if (visitor == null || !visitor.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException();
        }
        Product product = products.find(id);
        if (product == null) throw new NoSuchElementException();
        return new Detail(product, client.send(visitor, product));
    }
}
