/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.security.audit;


import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.entity.BaseEntity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Entity listener for setting associated mills on entities before persisting or updating.
 * This class listens for entity lifecycle events and sets the associated mills based on the current user's authentication details.
 */
@Component
public class AssociatedMillsEntityListener {

    /**
     * Sets the associated mills on the given entity before persisting or updating.
     * This method retrieves the current user's authentication details and sets the associated mills accordingly.
     *
     * @param entity the entity to set associated mills on
     */
    @PrePersist
    @PreUpdate
    public void setAssociatedMills(BaseEntity entity) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !authentication.getPrincipal().equals("anonymousUser")) {
            Object details = authentication.getDetails();
            if (details instanceof AuthUserDetails userDetails) {
                List<Long> mills = userDetails.getMills();
                entity.setAssociatedMillIds(mills);
            }
        }
    }
}
