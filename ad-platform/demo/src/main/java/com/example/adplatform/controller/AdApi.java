package com.example.adplatform.controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.domain.Category;
import com.example.adplatform.dto.AdEdit;
import com.example.adplatform.dto.AdRow;
import com.example.adplatform.service.AdvertiserAdService;
import com.example.adplatform.service.LoginUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/advertiser/ads")
public class AdApi {

    private final AdvertiserAdService ads;

    public AdApi(AdvertiserAdService ads) {
        this.ads = ads;
    }

    record Draft(String name, String creativeUrl, String budgetAmount, String category,
                 Long productId, UUID requestId) {}

    @GetMapping("/reviews")
    List<AdvertiserAdService.Review> reviews(@AuthenticationPrincipal LoginUser user,
                                            @RequestParam long productId) {
        return ads.reviews(user.getMemberId(), productId);
    }

    @GetMapping("/categories")
    List<String> categories() {
        return Category.TARGETS;
    }

    @GetMapping
    List<AdRow> list(@AuthenticationPrincipal LoginUser user,
                     @RequestParam(required = false) AdStatus status) {
        return ads.findMyAds(user.getMemberId(), status);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdvertiserAdService.Receipt create(@AuthenticationPrincipal LoginUser user, @RequestBody Draft form) {
        String name = form.name() == null ? "" : form.name();
        var amount = budget(form.budgetAmount());
        if (form.requestId() != null || form.productId() != null) {
            return ads.submitProduct(user.getMemberId(), form.requestId(),
                    form.productId() == null ? 0 : form.productId(), name, form.creativeUrl(), amount, form.category());
        }
        return ads.submitAd(user.getMemberId(), name, form.creativeUrl(), amount, form.category());
    }

    @GetMapping("/{id}/edit")
    AdEdit edit(@AuthenticationPrincipal LoginUser user, @PathVariable long id) {
        long owner = user.getMemberId();
        return ads.findRejected(owner, id).orElseThrow(() -> {
            checkOwner(owner, id);
            return conflict();
        });
    }

    @PostMapping("/{id}/resubmit")
    Map<String, Long> resubmit(@AuthenticationPrincipal LoginUser user,
                               @PathVariable long id, @RequestBody Draft form) {
        long owner = user.getMemberId();
        checkOwner(owner, id);
        if (!ads.resubmitAd(owner, id, form.productId(), form.creativeUrl(), budget(form.budgetAmount()))) {
            throw conflict();
        }
        return Map.of("savedId", id);
    }

    private void checkOwner(long owner, long id) {
        if (!ads.ownsAd(owner, id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权访问该广告");
        }
    }

    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "这条广告的审核状态已变化，请在列表中查看最新状态。");
    }

    private static BigDecimal budget(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("请填写预算");
        }
        try {
            return new BigDecimal(value.strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("预算格式不正确，请填写数字", ex);
        }
    }
}
