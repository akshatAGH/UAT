/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.audit;

import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * AuditorAware implementation that retrieves the current auditor's associated mills.
 * This class implements the AuditorAware interface to provide auditing information.
 * It retrieves the current auditor's associated mills from the security context.
 */
@Component
public class AssociatedMillsAuditorAware implements AuditorAware<List<Long>> {

    /**
     * Retrieves the current auditor's associated mills.
     *
     * @return an Optional containing the list of associated mills if available, otherwise an empty Optional
     */
    @Override
    public Optional<List<Long>> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            return Optional.empty();
        }

        Object details = authentication.getDetails();
        if (details instanceof AuthUserDetails userDetails) {
            return Optional.ofNullable(userDetails.getMills());
        }

        return Optional.empty();
    }
}
