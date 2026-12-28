package com.example.adplatform.config;

import com.example.adplatform.service.AccountSetup;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(name = "ad.init.enabled", havingValue = "true")
    public ApplicationRunner initUsers(AccountSetup setup, Environment env) {
        return args -> {
            setup.init(env.getProperty("ad.init.admin"),
                    env.getProperty("ad.init.first"), env.getProperty("ad.init.second"));
            setup.media("news", "新闻站", env.getProperty("ad.init.news"));
            setup.media("feed", "图文站", env.getProperty("ad.init.feed"));
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain adSecurity(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/admin/**", "/advertiser/**", "/publisher/**", "/api/**")
                .authorizeHttpRequests(rules -> {
                    rules.requestMatchers("/api/session").hasAnyRole("ADMIN", "ADVERTISER", "PUBLISHER");
                    rules.requestMatchers("/publisher/slots", "/api/publisher/slots", "/api/publisher/slots/**")
                            .hasRole("PUBLISHER");
                    rules.requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN");
                    rules.requestMatchers("/api/advertiser/views", "/api/advertiser/ads", "/api/advertiser/ads/*/edit",
                            "/api/advertiser/ads/reviews",
                            "/api/advertiser/ads/categories", "/api/advertiser/ads/*/resubmit").hasRole("ADVERTISER");
                    rules.requestMatchers("/advertiser/ads", "/advertiser/ads/*/edit",
                            "/advertiser/ads/*/resubmit").hasRole("ADVERTISER");
                    rules.anyRequest().denyAll();
                })
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
