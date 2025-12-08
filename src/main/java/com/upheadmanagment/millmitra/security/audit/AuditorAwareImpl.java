/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.audit;

import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.entity.auth.User;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * AuditorAware implementation that retrieves the current auditor's ID.
 * This class implements the AuditorAware interface to provide auditing information.
 * It retrieves the current auditor's ID from the security context.
 */
@Slf4j
@Component
public class AuditorAwareImpl implements AuditorAware<Long> {

    /**
     * Initializes the AuditorAwareImpl bean.
     * This method is called after the bean's properties have been set.
     */
    @PostConstruct
    public void init() {
        log.info("AuditorAwareImpl bean is loaded");
    }

    /**
     * Retrieves the current auditor's ID.
     *
     * @return an Optional containing the ID of the current auditor if available, otherwise an empty Optional
     */
    @Override
    public Optional<Long> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            return Optional.empty(); // If no authenticated user, return empty
        } else {
            try {
                User user = (User) authentication.getPrincipal();
                AuthUserDetails userDetails = (AuthUserDetails) authentication.getDetails();
                List<Long> millIds = userDetails.getMills();
                return Optional.of(user.getId());
            } catch (Exception e) {
                log.error("Error while getting current user", e);
                return Optional.empty();
            }
        }

    }
}
