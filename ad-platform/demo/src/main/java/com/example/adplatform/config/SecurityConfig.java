package com.example.adplatform.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain adSecurity(HttpSecurity http, InMemoryUserDetailsManager users,
            @Value("${ad.merchant.password:}") String merchantPwd) throws Exception {
        if (!merchantPwd.isBlank()) {
            var encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
            users.createUser(User.withUsername("merchant")
                    .password(encoder.encode(merchantPwd))
                    .roles("ADVERTISER")
                    .build());
        }

        return http
                .securityMatcher("/admin/**", "/advertiser/**")
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/advertiser/ads").permitAll()
                        .requestMatchers("/advertiser/ads/*/edit", "/advertiser/ads/*/resubmit")
                            .hasRole("ADVERTISER")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .build();
    }
}
