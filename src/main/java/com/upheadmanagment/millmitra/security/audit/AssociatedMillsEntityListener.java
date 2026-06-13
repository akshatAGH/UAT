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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Entity listener for setting associated mills on entities before persisting or updating.
 * This class listens for entity lifecycle events and sets the associated mills based on the current user's authentication details.
 */
@Slf4j
@Component
public class AssociatedMillsEntityListener {

    @PrePersist
    public void setAssociatedMillsOnCreate(BaseEntity entity) {
        applyAssociatedMills(entity, false);
    }

    @PreUpdate
    public void setAssociatedMillsOnUpdate(BaseEntity entity) {
        applyAssociatedMills(entity, true);
    }

    /**
     * Sets associated mills from the authenticated user's context.
     * On update, preserves existing mill IDs when no auth context is available
     * (e.g. scheduled auto check-out) so records remain visible in mill-scoped queries.
     */
    private void applyAssociatedMills(BaseEntity entity, boolean isUpdate) {
        try {
            List<Long> mills = resolveMillsFromAuth();
            if (mills != null) {
                entity.setAssociatedMillIds(mills);
                log.debug("AssociatedMillsEntityListener: Set mills={} for entity type={}", mills, entity.getClass().getSimpleName());
                return;
            }

            if (isUpdate && hasExistingMills(entity)) {
                log.debug("AssociatedMillsEntityListener: Preserving existing mills={} on update for entity type={}",
                        entity.getAssociatedMillIds(), entity.getClass().getSimpleName());
                return;
            }

            if (entity.getAssociatedMillIds() == null) {
                entity.setAssociatedMillIds(List.of());
            }
            log.debug("AssociatedMillsEntityListener: No mills resolved for entity type={}, isUpdate={}",
                    entity.getClass().getSimpleName(), isUpdate);
        } catch (Exception e) {
            log.error("AssociatedMillsEntityListener: Error while setting associated mills for entity type={}",
                    entity.getClass().getSimpleName(), e);
            if (!isUpdate || !hasExistingMills(entity)) {
                entity.setAssociatedMillIds(List.of());
            }
        }
    }

    private List<Long> resolveMillsFromAuth() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }

        Object details = authentication.getDetails();
        if (!(details instanceof AuthUserDetails userDetails)) {
            return null;
        }

        List<Long> mills = userDetails.getMills();
        if (mills == null || mills.isEmpty()) {
            log.warn("AssociatedMillsEntityListener: Authenticated user has no mills assigned");
            return List.of();
        }
        return mills;
    }

    private boolean hasExistingMills(BaseEntity entity) {
        List<Long> existingMills = entity.getAssociatedMillIds();
        return existingMills != null && !existingMills.isEmpty();
    }
}
