package com.sky.takeout.config;

import com.sky.takeout.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless JWT security. EMPLOYEE logins get ROLE_ADMIN and reach /api/admin,
 * CUSTOMER logins get ROLE_USER and reach /api/user. The menu and the shop
 * status are open so visitors can browse before signing in.
 */
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // The two Vue builds are served from this application:
                        // the customer site at / and the dashboard at /admin/.
                        .requestMatchers(
                                "/", "/index.html", "/assets/**", "/images/**",
                                "/admin", "/admin/", "/admin/index.html",
                                "/admin/assets/**", "/admin/images/**",
                                "/favicon.ico").permitAll()
                        .requestMatchers(
                                "/api/admin/employee/login",
                                "/api/user/login",
                                "/api/user/register",
                                "/api/user/menu/**",
                                "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/shop").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/user/**").hasRole("USER")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
