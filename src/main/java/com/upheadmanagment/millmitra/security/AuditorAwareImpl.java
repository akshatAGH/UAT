/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security;

import com.upheadmanagment.millmitra.configuration.UserAuthProvider;
import com.upheadmanagment.millmitra.entity.User;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
public class AuditorAwareImpl implements AuditorAware<Long> {

    @Autowired
    private UserAuthProvider userAuthProvider;

    @PostConstruct
    public void init() {
        log.info("AuditorAwareImpl bean is loaded");
    }

    @Override
    public Optional<Long> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            log.warn("No authenticated user found.");//TODO: Getting null pointer exception here for /api/v1/mill-mitra/dispatch/product-bhaav/create route
            return Optional.empty(); // If no authenticated user, return empty
        }

        try {
            User user = (User) authentication.getPrincipal();
            return Optional.of(user.getId()); // Return the user's ID
        } catch (Exception e) {
            log.error("Error while getting current user", e);
            return Optional.empty();
        }

    }
}
