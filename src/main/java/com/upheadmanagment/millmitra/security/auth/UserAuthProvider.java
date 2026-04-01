/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.auth;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.entity.auth.Role;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.auth.UserMill;
import com.upheadmanagment.millmitra.entity.auth.UserRoles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.auth.RoleRepo;
import com.upheadmanagment.millmitra.repository.auth.UserMillRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.auth.UserRolesRepo;
import com.upheadmanagment.millmitra.utils.EncryptionAndDecryption;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.UserInformationFromCache;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

/**
 * UserAuthProvider is responsible for creating and validating JWT tokens for user authentication.
 * It also provides methods to retrieve user details and roles from the token.
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class UserAuthProvider {

    @Value("${mill_mitra.jwt.token.jwt-secret}")
    private String secretKey;
    @Value("${mill_mitra.jwt.token.expire-length}")
    private Long validityInMilliseconds;

    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private UserInformationFromCache userInformationFromCache;
    @Autowired
    private UserRolesRepo userRolesRepo;
    @Autowired
    private RoleRepo roleRepo;
    @Autowired
    private EncryptionAndDecryption encryptionAndDecryption;

    /**
     * Initializes the secret key by encoding it in Base64 format.
     */
    @PostConstruct
    protected void init() {
        secretKey = Base64.getEncoder().encodeToString(secretKey.getBytes());
    }

    /**
     * Creates a JWT token for the given username.
     *
     * @param username the username for which the token is created
     * @return the generated JWT token
     */
    public String createToken(String username) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + validityInMilliseconds);
        List<String> role;
        User user = userInformationFromCache.getUserFromCache(username);
        List<UserRoles> userRoleMapper = userRolesRepo.findAllByUserIdAndDeletedFalse(user.getId());
        if (userRoleMapper == null) {
            role = List.of();
        } else {
            List<Role> userRole = roleRepo.findAllById(userRoleMapper.stream().map(UserRoles::getRoleId).toList());
            if (userRole.isEmpty()) {
                role = List.of();
            } else {
                role = userRole.stream().map(e -> e.getRoleName().name()).toList();
            }
        }
        List<Long> mills = userMillRepo.findAllByUserIdAndDeletedFalse(user.getId()).stream().map(UserMill::getMillId).toList();
        return JWT.create()
                .withIssuer(username)
                .withIssuedAt(now)
                .withExpiresAt(validity)
                .withClaim("role", encryptionAndDecryption.encrypt(String.valueOf(role)))
                .withClaim("mills", encryptionAndDecryption.encrypt(String.valueOf(mills)))
                .sign(Algorithm.HMAC256(secretKey));
    }

    /**
     * Validates the given JWT token and retrieves user details from it.
     *
     * @param token the JWT token to validate
     * @return the authentication object containing user details
     */
    public Authentication validateToken(String token) {
        JWTVerifier verifier = JWT.require(Algorithm.HMAC256(secretKey)).build();
        DecodedJWT decoded = verifier.verify(token);
//        User user = userRepo.findByUsername(decoded.getIssuer()).orElseThrow(() -> new EntityNotFoundException("Unknown user"));
        String roleClaim = encryptionAndDecryption.decrypt(decoded.getClaim("role").asString()).replaceAll("[\\[\\]]", "");
        String millsClaim = encryptionAndDecryption.decrypt(decoded.getClaim("mills").asString()).replaceAll("[\\[\\]]", "");
        List<String> roles = StringUtils.hasLength(roleClaim) ? Stream.of(roleClaim.split(",\\s*")).toList() : List.of();
        List<Long> mills = StringUtils.hasLength(millsClaim) ? Stream.of(millsClaim.split(",\\s*")).map(Long::parseLong).toList() : List.of();

        AuthUserDetails details = new AuthUserDetails(roles, mills);
        User user = userInformationFromCache.getUserFromCache(decoded.getIssuer());
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(user, null, new ArrayList<>());
        usernamePasswordAuthenticationToken.setDetails(details);
        return usernamePasswordAuthenticationToken;
    }

    /**
     * Retrieves the current authenticated user from the security context.
     *
     * @return the authenticated user
     * @throws AppException             if an application error occurs
     * @throws InvalidArgumentException if the user is not authenticated
     */
    public User getUser() throws AppException, InvalidArgumentException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.exception.unknownUser.message", null));
        } else {
            try {
//                log.info("authentication: {}", authentication.getPrincipal());
                return (User) authentication.getPrincipal();
            } catch (Exception e) {
                throw new AppException(massagesUtil.languageProcess("global.exception.invalidToken.message", null));
            }
        }
    }

    /**
     * Retrieves the user details from the security context.
     *
     * @return the authenticated user's details
     */
    public AuthUserDetails getUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            return AuthUserDetails.builder().roles(List.of()).mills(List.of()).build();
        } else {
            return (AuthUserDetails) authentication.getDetails();
        }
    }
}
