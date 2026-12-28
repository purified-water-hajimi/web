package com.example.adplatform.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SourceRepo {
    private final JdbcTemplate db;

    public SourceRepo(JdbcTemplate db) {
        this.db = db;
    }

    public record Link(long productId, Long adId) {}

    public Link reserve(long owner, String key, long product) {
        db.update("""
                INSERT INTO ad_sources(merchant_id, request_id, product_id) VALUES (?,?,?)
                ON DUPLICATE KEY UPDATE product_id=ad_sources.product_id
                """, owner, key, product);
        return db.queryForObject("""
                SELECT product_id, ad_id FROM ad_sources
                WHERE merchant_id=? AND request_id=? FOR UPDATE
                """, (rs, i) -> new Link(rs.getLong(1), rs.getObject(2, Long.class)), owner, key);
    }

    public boolean linked(long owner, long product, long ad) {
        return db.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM ad_sources
                WHERE merchant_id=? AND product_id=? AND ad_id=?)
                """, Boolean.class, owner, product, ad);
    }

    public void bind(long owner, String key, long id) {
        if (db.update("UPDATE ad_sources SET ad_id=? WHERE merchant_id=? AND request_id=? AND ad_id IS NULL",
                id, owner, key) != 1) throw new IllegalStateException("广告关联失败");
    }
}
