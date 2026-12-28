package com.example.shop;

import java.math.BigDecimal;
import java.net.URI;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AdService {
    private final SellerMapper sellers;
    private final PlatformClient platform;
    private final String seller;

    public AdService(SellerMapper sellers, PlatformClient platform, @Value("${shop.seller:seller}") String seller) {
        this.sellers = sellers;
        this.platform = platform;
        this.seller = seller;
    }

    public record Form(UUID requestId, String creativeUrl, String budgetAmount) {}

    private SellerMapper.Row owned(String owner, long id) {
        var product = sellers.owned(owner, id);
        if (product == null) throw new NoSuchElementException();
        if (!seller.equals(owner)) throw new IllegalArgumentException("该店铺尚未绑定广告平台账号");
        return product;
    }

    public PlatformClient.Review[] reviews(String owner, long id) {
        owned(owner, id);
        return platform.reviews(id);
    }

    public PlatformClient.Receipt submit(String owner, long id, Form form) {
        var product = owned(owner, id);
        if (form.requestId() == null) throw new IllegalArgumentException("缺少提交编号");
        var data = validate(product, form);
        return platform.submit(new PlatformClient.Draft(form.requestId(), id, product.name(),
                product.category(), data.creativeUrl(), data.budgetAmount()));
    }

    public boolean resubmit(String owner, long id, long adId, Form form) {
        var product = owned(owner, id);
        if (adId <= 0) throw new IllegalArgumentException("广告编号无效");
        return platform.resubmit(adId, validate(product, form));
    }

    private PlatformClient.Edit validate(SellerMapper.Row product, Form form) {
        if (!product.listed()) throw new IllegalArgumentException("请先上架该商品");
        String url = form.creativeUrl() == null ? "" : form.creativeUrl().strip();
        if (!valid(url)) throw new IllegalArgumentException("请填写有效的 HTTP 或 HTTPS 图片地址");
        String raw = form.budgetAmount() == null ? "" : form.budgetAmount().strip();
        if (!raw.matches("[0-9]{1,10}([.][0-9]{1,2})?") || new BigDecimal(raw).signum() <= 0) {
            throw new IllegalArgumentException("预算必须大于零，整数最多 10 位，小数最多 2 位");
        }
        return new PlatformClient.Edit(product.id(), url, raw);
    }

    private boolean valid(String url) {
        if (url.length() > 500) return false;
        try {
            var uri = URI.create(url);
            return uri.getHost() != null && uri.getUserInfo() == null && uri.getPort() <= 65535
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
