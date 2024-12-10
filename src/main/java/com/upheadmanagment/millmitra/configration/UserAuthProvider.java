/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.configration;

import java.util.Date;
import java.util.Base64;
import java.util.Collections;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.upheadmanagment.millmitra.entity.User;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.exception.MissingHeaderException;
import com.upheadmanagment.millmitra.repository.UserRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


@RequiredArgsConstructor
@Component
public class UserAuthProvider {

    @Value("${security.jwt.token.secret-key:secret-key}")
    private String secretKey;

    @Value("${mill_mitra.jwt.token.expire-length}")
    private Long validityInMilliseconds;

    @Autowired
    private UserRepo userRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostConstruct
    protected void init() {
        secretKey = Base64.getEncoder().encodeToString(secretKey.getBytes());
    }

    public String createToken(String username) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + validityInMilliseconds);

        return JWT.create()
                .withIssuer(username)
                .withIssuedAt(now)
                .withExpiresAt(validity)
                .sign(Algorithm.HMAC256(secretKey));
    }

    public Authentication validateToken(String token) {
        JWTVerifier verifier = JWT.require(Algorithm.HMAC256(secretKey)).build();
        DecodedJWT decoded = verifier.verify(token);
        User user = userRepo.findByUsername(decoded.getIssuer()).orElseThrow(() -> new EntityNotFoundException("Unknown user"));
        return new UsernamePasswordAuthenticationToken(user, null, Collections.emptyList());
    }

    public User getUser() throws AppException, InvalidArgumentException, MissingHeaderException {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            assert attributes != null;
            HttpServletRequest request = attributes.getRequest();
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            String[] elements = header.split(" ");

            if (elements.length == 2 && "Bearer".equals(elements[0])) {
                JWTVerifier verifier = JWT.require(Algorithm.HMAC256(secretKey)).build();
                DecodedJWT decoded = verifier.verify(elements[1]);
                return userRepo.findByUsername(decoded.getIssuer()).orElseThrow(() -> {
                    try {
                        return new AppException(massagesUtil.languageProcess("global.exception.unknownUser.massage", null));
                    } catch (InvalidArgumentException | MissingHeaderException e) {
                        throw new RuntimeException(e);
                    }
                });
            } else {
                throw new AppException(massagesUtil.languageProcess("global.exception.invalidToken.massage", null));
            }
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("global.exception.invalidToken.massage", null));
        }
    }

}
