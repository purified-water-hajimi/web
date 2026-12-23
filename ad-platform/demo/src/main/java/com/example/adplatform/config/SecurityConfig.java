package com.example.adplatform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain adSecurity(HttpSecurity http, MerchantAccounts accounts) throws Exception {
        return http
                .securityMatcher("/admin/**", "/advertiser/**")
                .authorizeHttpRequests(rules -> {
                    rules.requestMatchers("/admin/**").hasRole("ADMIN");
                    if (!accounts.enabled()) {
                        rules.requestMatchers("/advertiser/ads").permitAll();
                    }
                    rules.requestMatchers("/advertiser/ads", "/advertiser/ads/*/edit",
                            "/advertiser/ads/*/resubmit").hasRole("ADVERTISER");
                    rules.anyRequest().denyAll();
                })
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
