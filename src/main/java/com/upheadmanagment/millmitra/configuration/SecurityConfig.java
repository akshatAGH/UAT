/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.configuration;

import com.upheadmanagment.millmitra.security.BasicAuthenticationEntryPoint;
import com.upheadmanagment.millmitra.security.JwtAuthFilter;
import com.upheadmanagment.millmitra.security.RequestLoggingFilter;
import com.upheadmanagment.millmitra.security.UserAuthenticationEntryPoint;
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
import org.springframework.security.core.context.SecurityContextHolder;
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

    @Bean
    @Order(2)
    SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**", "/img/**", "/media/**")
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
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(userAuthenticationEntryPoint));
        return http.build();
    }

    @Bean
    @Order(1)
    SecurityFilterChain actuatorSecurityFilterChain(HttpSecurity http, RequestLoggingFilter requestLoggingFilter) throws Exception {
        http
                .securityMatcher("/actuator/**", "/instances/**", "/")
                .addFilterBefore(requestLoggingFilter, BasicAuthenticationFilter.class)
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login").permitAll().anyRequest().authenticated())
                .formLogin(httpSecurityFormLoginConfigurer -> httpSecurityFormLoginConfigurer.loginPage("/login").defaultSuccessUrl("/application", true).permitAll())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(basicAuthenticationEntryPoint))
                .sessionManagement(sessionManagement -> sessionManagement.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        return http.build();
    }


    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.addAllowedOrigin("http://localhost:5173");
        config.addAllowedOrigin("http://74.225.148.84");
        config.addAllowedOrigin("http://74.225.148.84:3000");
        config.addAllowedOrigin("https://console.botpe.in");
        config.addAllowedHeader("*");
        config.setAllowedMethods(Arrays.asList(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()));
        config.setMaxAge(MAX_AGE);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5); // Number of concurrent threads
        executor.setMaxPoolSize(10); // Maximum number of concurrent threads
        executor.setQueueCapacity(500); // Queue capacity
        executor.initialize();
        return executor;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        log.info("Creating in-memory user details service");
        String encodedPassword = passwordEncoder().encode("admin");
        UserDetails user = User.withUsername("admin")
                .password(encodedPassword)
                .build();
        log.info("BasicAuthenticationEntryPoint.commence() called : {}", SecurityContextHolder.getContext().getAuthentication());
        return new InMemoryUserDetailsManager(user);
    }

}