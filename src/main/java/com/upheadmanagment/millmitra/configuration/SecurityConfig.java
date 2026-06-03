/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.security.auth.BasicAuthenticationEntryPoint;
import com.upheadmanagment.millmitra.security.auth.JwtAuthFilter;
import com.upheadmanagment.millmitra.security.auth.UserAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Arrays;
import java.util.concurrent.Executor;

/**
 * Security configuration class for the application.
 * It configures security settings, including authentication, authorization, CORS, and session management.
 */
@Slf4j
@RequiredArgsConstructor
@Configuration
@EnableWebMvc
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private static final Long MAX_AGE = 3600L;
    private final UserAuthenticationEntryPoint userAuthenticationEntryPoint;
    private final BasicAuthenticationEntryPoint basicAuthenticationEntryPoint;
    private final JwtAuthFilter jwtAuthFilter;

    /**
     * This method configures the security filter chain for the application.
     * It sets up CORS, CSRF, session management, and authorization rules.
     *
     * @param http the HttpSecurity object to configure
     * @return the configured SecurityFilterChain
     * @throws Exception if an error occurs during configuration
     */
    @Bean
    @Order(2)
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .addFilterBefore(jwtAuthFilter, BasicAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests((auths) -> auths
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/img/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/media/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/sauda/make-a-request").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/transport-request/sauda/network/callback").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/dispatch/process").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/mill-mitra/test/test").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/mill-mitra/dispatch/get-init/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/dispatch/get-product-info/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/dispatch/get-negotiation/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/sauda/get-negotiation/whatsapp").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/mill-mitra/tally/feedBack").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tally/voucher-sync").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/sync/weight").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/mill-mitra/inbounding/voucher-up/preview").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/collection/create").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/mill-mitra/tally/sales/voucher-up/preview").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/mill-mitra/inventory/purchase-orders/report/preview").permitAll()
                        // Only create-or-update is auth-free for temporary-leader
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/temporary-leader/create-or-update").permitAll()
                        // Only create-or-update is auth-free for stock-item
                        .requestMatchers(HttpMethod.POST, "/api/v1/mill-mitra/stock-item/create-or-update").permitAll()
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(userAuthenticationEntryPoint));
        return http.build();
    }

    /**
     * This method configures the security filter chain for the actuator endpoints.
     * It sets up basic authentication and authorization rules for accessing actuator endpoints.
     *
     * @param http the HttpSecurity object to configure
     * @return the configured SecurityFilterChain
     * @throws Exception if an error occurs during configuration
     */
    @Bean
    @Order(1)
    SecurityFilterChain actuatorSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/actuator/**")
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(basicAuthenticationEntryPoint))
                .sessionManagement(sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        return http.build();
    }

    /**
     * This method configures the password encoder to be used for encoding passwords.
     * In this case, it uses BCryptPasswordEncoder.
     *
     * @return the configured PasswordEncoder
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * This method configures CORS (Cross-Origin Resource Sharing) for the application.
     * It allows specific origins, headers, and HTTP methods for cross-origin requests.
     *
     * @return the configured CorsConfigurationSource
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.addAllowedOrigin("http://localhost:5173");
        config.addAllowedOrigin("http://localhost:4001");
        config.addAllowedOrigin("http://3.111.189.180");
        config.addAllowedOrigin("http://3.111.189.180:3001");
        config.addAllowedOrigin("https://console.botpe.in");
        config.addAllowedOrigin("http://168.144.65.216:3000/");
        config.addAllowedOrigin("http://168.144.65.216:3000");
        config.addAllowedOrigin("http://168.144.65.216");
        config.addAllowedOrigin("http://168.144.65.216/");
        config.addAllowedOrigin("http://13.233.253.194:3000/");
        config.addAllowedOrigin("http://13.233.253.194:3000");
        config.addAllowedOrigin("http://13.233.253.194");
        config.addAllowedOrigin("http://13.233.253.194/");
        config.addAllowedHeader("*");
        config.setAllowedMethods(Arrays.asList(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.OPTIONS.name()));
        config.setMaxAge(MAX_AGE);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /**
     * This method configures an asynchronous executor for handling asynchronous tasks.
     * It uses a ThreadPoolTaskExecutor with a core pool size, maximum pool size, and queue capacity.
     *
     * @return the configured Executor
     */
    @Bean
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5); // Number of concurrent threads
        executor.setMaxPoolSize(10); // Maximum number of concurrent threads
        executor.setQueueCapacity(200); // Queue capacity
        executor.initialize();
        return executor;
    }

    /**
     * This method configures an in-memory user details service for authentication.
     * It creates a user with the username "admin" and the password "admin".
     *
     * @return the configured UserDetailsService
     */
    @Bean
    public UserDetailsService userDetailsService() {
        log.info("Creating in-memory user details service");
        String encodedPassword = passwordEncoder().encode("admin");
        UserDetails user = User.withUsername("admin")
                .password(encodedPassword)
                .roles("DEVELOPER")
                .build();
        log.info("In-memory user details service initialized");
        return new InMemoryUserDetailsManager(user);
    }

}