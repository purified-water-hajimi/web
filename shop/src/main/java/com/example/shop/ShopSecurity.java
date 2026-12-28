package com.example.shop;

import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;

@Configuration
public class ShopSecurity {
    @Bean
    PasswordEncoder encoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    ApplicationRunner init(SellerMapper sellers, PasswordEncoder encoder,
                           @Value("${seller.init:}") String pwd) {
        return args -> {
            if (pwd.isEmpty() || sellers.hash("seller") != null) return;
            if (pwd.isBlank() || pwd.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("商家密码不能为空且不能超过 72 字节");
            }
            sellers.setup(encoder.encode(pwd));
        };
    }

    @Bean
    UserDetailsService accounts(SellerMapper sellers) {
        return login -> {
            String hash = sellers.hash(login);
            if (hash == null) throw new UsernameNotFoundException("登录失败");
            return User.withUsername(login).password(hash).roles("SELLER").build();
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.securityMatcher("/seller", "/seller/**")
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/seller", "/seller/session", "/seller/login").permitAll()
                        .anyRequest().hasRole("SELLER"))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .formLogin(form -> form.loginPage("/seller").loginProcessingUrl("/seller/login")
                        .successHandler((req, res, user) -> res.setStatus(204))
                        .failureHandler((req, res, ex) -> res.setStatus(401)))
                .logout(out -> out.logoutUrl("/seller/logout")
                        .logoutSuccessHandler((req, res, user) -> res.setStatus(204)))
                .build();
    }
}
